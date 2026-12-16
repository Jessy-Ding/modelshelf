package repository.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.AssetType;
import model.Catalog;
import model.CatalogItem;
import model.CatalogFieldRules;
import model.DifficultyLevel;
import model.ItemCategory;
import repository.CatalogRepository;
import repository.RepositoryErrors;
import repository.RepositoryException;
import repository.RepositoryPaths;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * JSON-backed implementation of {@link CatalogRepository}.
 */
public class JsonCatalogRepository implements CatalogRepository {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Loads catalog reference data from a JSON document.
     *
     * @param path filesystem or classpath location
     * @return loaded catalog
     */
    @Override
    public Catalog loadCatalog(String path) {
        try (InputStream inputStream = RepositoryPaths.openInputStream(path)) {
            JsonNode root = objectMapper.readTree(inputStream);
            JsonNode itemsNode = root.path("items");
            if (!itemsNode.isArray()) {
                throw new RepositoryException(RepositoryErrors.invalidStructure(path, "catalog must contain an 'items' array"));
            }
            List<CatalogItem> items = new ArrayList<>();
            for (JsonNode itemNode : itemsNode) {
                CatalogItem item = readItem(path, itemNode);
                if (!CatalogFieldRules.isAllowedModality(item.getModality())) {
                    throw new RepositoryException(RepositoryErrors.invalidValue(path,
                            "catalog item '%s' uses unsupported modality '%s'"
                                    .formatted(item.getId(), item.getModality())));
                }
                if (!CatalogFieldRules.isAllowedLicense(item.getLicense())) {
                    throw new RepositoryException(RepositoryErrors.invalidValue(path,
                            "catalog item '%s' uses unsupported license '%s'"
                                    .formatted(item.getId(), item.getLicense())));
                }
                if (!CatalogFieldRules.isAllowedTaskType(item.getTaskType())) {
                    throw new RepositoryException(RepositoryErrors.invalidValue(path,
                            "catalog item '%s' uses unsupported taskType '%s'"
                                    .formatted(item.getId(), item.getTaskType())));
                }
                items.add(item);
            }
            return new Catalog(items);
        } catch (IOException | RuntimeException exception) {
            if (exception instanceof RepositoryException repositoryException) {
                throw repositoryException;
            }
            throw new RepositoryException(RepositoryErrors.loadFailure(path), exception);
        }
    }

    /**
     * Saves catalog reference data to a JSON document using the same schema as the bundled seed file.
     *
     * @param catalog catalog to persist
     * @param path filesystem location
     */
    public void saveCatalog(Catalog catalog, String path) {
        java.nio.file.Path outputPath = RepositoryPaths.writablePath(path);
        List<Map<String, Object>> serializedItems = new ArrayList<>();
        for (CatalogItem item : catalog.getAllItems()) {
            Map<String, Object> serialized = new LinkedHashMap<>();
            serialized.put("id", item.getId());
            serialized.put("name", item.getName());
            serialized.put("assetType", item.getAssetType().name());
            serialized.put("category", item.getCategory().name());
            serialized.put("taskType", item.getTaskType());
            serialized.put("modality", item.getModality());
            serialized.put("license", item.getLicense());
            serialized.put("difficulty", item.getDifficulty().name());
            serialized.put("releaseYear", Integer.valueOf(item.getReleaseYear()));
            serialized.put("organization", item.getOrganization());
            serialized.put("sizeLabel", item.getSizeLabel());
            serialized.put("description", item.getDescription());
            serialized.put("impactNote", item.getImpactNote());
            serialized.put("sourceLink", item.getSourceLink());
            serialized.put("thumbnailPath", item.getThumbnailPath());
            serialized.put("tags", item.getTags().stream().sorted().toList());
            serializedItems.add(serialized);
        }
        try {
            RepositoryPaths.replaceFile(outputPath, temp -> objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(temp.toFile(), Map.of("items", serializedItems)));
        } catch (IOException exception) {
            throw new RepositoryException(RepositoryErrors.saveFailure(path), exception);
        }
    }

    /**
     * Converts a single JSON item node into a validated {@link CatalogItem}.
     *
     * @param path source location used in error messages
     * @param itemNode JSON node describing one catalog item
     * @return validated catalog item
     */
    private CatalogItem readItem(String path, JsonNode itemNode) {
        String itemId = itemNode.path("id").asText();
        try {
            return new CatalogItem.Builder()
                    .id(itemId)
                    .name(itemNode.path("name").asText())
                    .assetType(parseEnum(path, itemId, "assetType", itemNode.path("assetType").asText(), AssetType.class))
                    .category(parseEnum(path, itemId, "category", itemNode.path("category").asText(), ItemCategory.class))
                    .taskType(itemNode.path("taskType").asText())
                    .modality(itemNode.path("modality").asText())
                    .license(itemNode.path("license").asText())
                    .difficulty(parseEnum(path, itemId, "difficulty", itemNode.path("difficulty").asText(), DifficultyLevel.class))
                    .releaseYear(itemNode.path("releaseYear").asInt())
                    .organization(itemNode.path("organization").asText(""))
                    .sizeLabel(itemNode.path("sizeLabel").asText(""))
                    .description(itemNode.path("description").asText(""))
                    .impactNote(itemNode.path("impactNote").asText(""))
                    .sourceLink(itemNode.path("sourceLink").asText(""))
                    .thumbnailPath(itemNode.path("thumbnailPath").asText(""))
                    .tags(readTags(itemNode.path("tags")))
                    .build();
        } catch (IllegalArgumentException exception) {
            throw new RepositoryException(RepositoryErrors.invalidValue(path,
                    "catalog item '%s' is invalid - %s".formatted(itemId, exception.getMessage())), exception);
        }
    }

    /**
     * Parses an enum field and wraps unsupported values in a repository-specific exception.
     *
     * @param path source location used in error messages
     * @param itemId catalog item ID being parsed
     * @param fieldName enum field name
     * @param rawValue raw enum literal from JSON
     * @param enumType target enum type
     * @return parsed enum constant
     * @param <T> enum type
     */
    private <T extends Enum<T>> T parseEnum(String path, String itemId, String fieldName,
                                            String rawValue, Class<T> enumType) {
        try {
            return Enum.valueOf(enumType, rawValue);
        } catch (IllegalArgumentException exception) {
            throw new RepositoryException(RepositoryErrors.invalidValue(path,
                    "catalog item '%s' uses unsupported %s '%s'".formatted(itemId, fieldName, rawValue)), exception);
        }
    }

    /**
     * Reads a JSON tag array into a mutable set of tag strings.
     *
     * @param tagsNode JSON tag array node
     * @return set containing the raw tag values
     */
    private HashSet<String> readTags(JsonNode tagsNode) {
        HashSet<String> tags = new HashSet<>();
        for (JsonNode tagNode : tagsNode) {
            tags.add(tagNode.asText());
        }
        return tags;
    }
}
