package repository.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.ItemStatus;
import model.UserItemData;
import repository.RepositoryErrors;
import repository.RepositoryException;
import repository.RepositoryPaths;
import repository.UserDataRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

/**
 * JSON-backed implementation of {@link UserDataRepository}.
 */
public class JsonUserDataRepository implements UserDataRepository {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Loads user data from a JSON document.
     *
     * @param path filesystem location
     * @return loaded user data keyed by item ID
     */
    @Override
    public Map<String, UserItemData> loadUserData(String path) {
        if (!Path.of(path).toFile().exists()) {
            return Map.of();
        }
        try {
            JsonNode root = objectMapper.readTree(RepositoryPaths.openReader(path));
            JsonNode userDataNode = root.path("userData");
            if (!userDataNode.isObject()) {
                throw new RepositoryException(RepositoryErrors.invalidStructure(path, "user-data file must contain a 'userData' object"));
            }
            Map<String, UserItemData> result = new HashMap<>();
            userDataNode.fieldNames().forEachRemaining(itemId -> {
                JsonNode node = userDataNode.path(itemId);
                HashSet<String> tags = new HashSet<>();
                for (JsonNode tagNode : node.path("userTags")) {
                    tags.add(tagNode.asText());
                }
                result.put(itemId, new UserItemData(
                        itemId,
                        node.path("notes").asText(""),
                        parseStatus(path, itemId, node.path("status").asText(ItemStatus.TO_EXPLORE.name())),
                        node.path("personalRating").asInt(0),
                        tags));
            });
            return result;
        } catch (IOException | RuntimeException exception) {
            if (exception instanceof RepositoryException repositoryException) {
                throw repositoryException;
            }
            throw new RepositoryException(RepositoryErrors.loadFailure(path), exception);
        }
    }

    /**
     * Parses a persisted item status and wraps unsupported values in a repository exception.
     *
     * @param path source location used in error messages
     * @param itemId item ID whose status is being parsed
     * @param rawValue raw persisted status value
     * @return parsed status enum
     */
    private ItemStatus parseStatus(String path, String itemId, String rawValue) {
        try {
            return ItemStatus.valueOf(rawValue);
        } catch (IllegalArgumentException exception) {
            throw new RepositoryException(RepositoryErrors.invalidValue(path,
                    "user data for '%s' uses unsupported status '%s'".formatted(itemId, rawValue)), exception);
        }
    }

    /**
     * Saves user data to a JSON document.
     *
     * @param userDataByItemId user data keyed by item ID
     * @param path filesystem location
     */
    @Override
    public void saveUserData(Map<String, UserItemData> userDataByItemId, String path) {
        Path outputPath = RepositoryPaths.writablePath(path);
        Map<String, Object> serialized = new HashMap<>();
        for (Map.Entry<String, UserItemData> entry : userDataByItemId.entrySet()) {
            UserItemData value = entry.getValue();
            serialized.put(entry.getKey(), Map.of(
                    "notes", value.getNotes(),
                    "status", value.getStatus().name(),
                    "personalRating", value.getPersonalRating(),
                    "userTags", value.getUserTags()
            ));
        }
        try {
            RepositoryPaths.replaceFile(outputPath, temp -> objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(temp.toFile(), Map.of("userData", serialized)));
        } catch (IOException exception) {
            throw new RepositoryException(RepositoryErrors.saveFailure(path), exception);
        }
    }
}
