package repository.csv;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import model.AssetType;
import model.Catalog;
import model.CatalogFieldRules;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import repository.CatalogRepository;
import repository.RepositoryErrors;
import repository.RepositoryException;
import repository.RepositoryPaths;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * CSV-backed catalog import repository.
 *
 * <p>The CSV format expects a header row using these column names:
 * {@code id,name,assetType,category,taskType,modality,license,difficulty,releaseYear,organization,sizeLabel,description,impactNote,sourceLink,thumbnailPath,tags}.
 * The {@code tags} column uses semicolon-separated tag values.</p>
 */
public class CsvCatalogImportRepository implements CatalogRepository {

    /**
     * Loads catalog reference data from a CSV document.
     *
     * @param path filesystem or classpath location
     * @return loaded catalog
     */
    @Override
    public Catalog loadCatalog(String path) {
        try (Reader reader = RepositoryPaths.openReader(path);
             CSVReader csvReader = new CSVReader(reader)) {
            String[] headerRow = csvReader.readNext();
            if (headerRow == null) {
                return new Catalog(List.of());
            }
            Map<String, Integer> indexByColumn = CsvRowIndex.indexHeader(path, headerRow);
            List<CatalogItem> items = new ArrayList<>();

            String[] row;
            while ((row = csvReader.readNext()) != null) {
                if (CsvRowIndex.isBlankRow(row)) {
                    continue;
                }
                CatalogItem item = readItem(path, indexByColumn, row);
                validateControlledValues(path, item);
                items.add(item);
            }
            return new Catalog(items);
        } catch (IOException | CsvValidationException exception) {
            throw new RepositoryException(RepositoryErrors.loadFailure(path), exception);
        } catch (RuntimeException exception) {
            if (exception instanceof RepositoryException repositoryException) {
                throw repositoryException;
            }
            throw new RepositoryException(RepositoryErrors.loadFailure(path), exception);
        }
    }

    /**
     * Converts one CSV row into a validated catalog item.
     *
     * @param path source location used in error messages
     * @param indexByColumn header-to-index lookup
     * @param row raw CSV row
     * @return validated catalog item
     */
    private CatalogItem readItem(String path, Map<String, Integer> indexByColumn, String[] row) {
        String itemId = CsvRowIndex.value(indexByColumn, row, "id");
        try {
            return new CatalogItem.Builder()
                    .id(itemId)
                    .name(CsvRowIndex.value(indexByColumn, row, "name"))
                    .assetType(parseEnum(path, itemId, "assetType",
                            CsvRowIndex.value(indexByColumn, row, "assettype"), AssetType.class))
                    .category(parseEnum(path, itemId, "category",
                            CsvRowIndex.value(indexByColumn, row, "category"), ItemCategory.class))
                    .taskType(CsvRowIndex.value(indexByColumn, row, "tasktype"))
                    .modality(CsvRowIndex.value(indexByColumn, row, "modality"))
                    .license(CsvRowIndex.value(indexByColumn, row, "license"))
                    .difficulty(parseEnum(path, itemId, "difficulty",
                            CsvRowIndex.value(indexByColumn, row, "difficulty"), DifficultyLevel.class))
                    .releaseYear(parsePositiveInt(path, itemId, "releaseYear",
                            CsvRowIndex.value(indexByColumn, row, "releaseyear")))
                    .organization(CsvRowIndex.optionalValue(indexByColumn, row, "organization"))
                    .sizeLabel(CsvRowIndex.optionalValue(indexByColumn, row, "sizelabel"))
                    .description(CsvRowIndex.optionalValue(indexByColumn, row, "description"))
                    .impactNote(CsvRowIndex.optionalValue(indexByColumn, row, "impactnote"))
                    .sourceLink(CsvRowIndex.optionalValue(indexByColumn, row, "sourcelink"))
                    .thumbnailPath(CsvRowIndex.optionalValue(indexByColumn, row, "thumbnailpath"))
                    .tags(parseTags(CsvRowIndex.optionalValue(indexByColumn, row, "tags")))
                    .build();
        } catch (IllegalArgumentException exception) {
            throw new RepositoryException(RepositoryErrors.invalidValue(path,
                    "catalog item '%s' is invalid - %s".formatted(itemId, exception.getMessage())), exception);
        }
    }

    /**
     * Validates controlled string values after a CSV row is converted into a catalog item.
     *
     * @param path source location used in error messages
     * @param item item to validate
     */
    private void validateControlledValues(String path, CatalogItem item) {
        if (!CatalogFieldRules.isAllowedModality(item.getModality())) {
            throw new RepositoryException(RepositoryErrors.invalidValue(path,
                    "catalog item '%s' uses unsupported modality '%s'".formatted(item.getId(), item.getModality())));
        }
        if (!CatalogFieldRules.isAllowedLicense(item.getLicense())) {
            throw new RepositoryException(RepositoryErrors.invalidValue(path,
                    "catalog item '%s' uses unsupported license '%s'".formatted(item.getId(), item.getLicense())));
        }
        if (!CatalogFieldRules.isAllowedTaskType(item.getTaskType())) {
            throw new RepositoryException(RepositoryErrors.invalidValue(path,
                    "catalog item '%s' uses unsupported taskType '%s'".formatted(item.getId(), item.getTaskType())));
        }
    }

    /**
     * Parses an enum field from one CSV cell.
     *
     * @param path source location used in error messages
     * @param itemId catalog item ID
     * @param fieldName enum field name
     * @param rawValue raw enum literal
     * @param enumType target enum type
     * @return parsed enum constant
     * @param <T> enum type
     */
    private <T extends Enum<T>> T parseEnum(String path, String itemId, String fieldName,
                                            String rawValue, Class<T> enumType) {
        try {
            return Enum.valueOf(enumType, rawValue.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new RepositoryException(RepositoryErrors.invalidValue(path,
                    "catalog item '%s' uses unsupported %s '%s'".formatted(itemId, fieldName, rawValue)), exception);
        }
    }

    /**
     * Parses a required positive integer field from a CSV cell.
     *
     * @param path source location used in error messages
     * @param itemId catalog item ID
     * @param fieldName field name
     * @param rawValue raw numeric literal
     * @return parsed positive integer
     */
    private int parsePositiveInt(String path, String itemId, String fieldName, String rawValue) {
        try {
            int parsed = Integer.parseInt(rawValue.trim());
            if (parsed <= 0) {
                throw new IllegalArgumentException(fieldName + " must be positive");
            }
            return parsed;
        } catch (IllegalArgumentException exception) {
            throw new RepositoryException(RepositoryErrors.invalidValue(path,
                    "catalog item '%s' uses invalid %s '%s'".formatted(itemId, fieldName, rawValue)), exception);
        }
    }

    /**
     * Parses a semicolon-delimited tag cell.
     *
     * @param rawTags raw tag cell
     * @return normalized tag set
     */
    private Set<String> parseTags(String rawTags) {
        Set<String> tags = new LinkedHashSet<>();
        if (rawTags == null || rawTags.isBlank()) {
            return tags;
        }
        for (String tag : rawTags.split(";")) {
            String trimmed = tag.trim();
            if (!trimmed.isEmpty()) {
                tags.add(trimmed);
            }
        }
        return tags;
    }

    /**
     * Small helper for resolving CSV header positions and values.
     */
    private static final class CsvRowIndex {

        private CsvRowIndex() {
        }

        /**
         * Builds a lookup from normalized header names to CSV column indexes.
         *
         * @param path source location used in validation messages
         * @param headerRow header row
         * @return header index map
         */
        private static Map<String, Integer> indexHeader(String path, String[] headerRow) {
            java.util.LinkedHashMap<String, Integer> index = new java.util.LinkedHashMap<>();
            for (int column = 0; column < headerRow.length; column++) {
                String normalized = normalizeHeader(headerRow[column]);
                if (!normalized.isEmpty()) {
                    index.put(normalized, Integer.valueOf(column));
                }
            }
            for (String required : List.of(
                    "id", "name", "assettype", "category", "tasktype", "modality",
                    "license", "difficulty", "releaseyear")) {
                if (!index.containsKey(required)) {
                    throw new RepositoryException(RepositoryErrors.invalidStructure(
                            path, "catalog CSV is missing required column '" + required + "'"));
                }
            }
            return index;
        }

        /**
         * Returns whether a row contains only blank cells.
         *
         * @param row candidate row
         * @return true when blank
         */
        private static boolean isBlankRow(String[] row) {
            for (String cell : row) {
                if (cell != null && !cell.isBlank()) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Reads a required CSV value.
         *
         * @param index header lookup
         * @param row CSV row
         * @param header normalized header name
         * @return trimmed required value
         */
        private static String value(Map<String, Integer> index, String[] row, String header) {
            Integer column = index.get(header);
            if (column == null || column.intValue() >= row.length) {
                throw new IllegalArgumentException("missing required column: " + header);
            }
            String value = row[column.intValue()];
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException(header + " must not be blank");
            }
            return value.trim();
        }

        /**
         * Reads an optional CSV value.
         *
         * @param index header lookup
         * @param row CSV row
         * @param header normalized header name
         * @return trimmed value or empty string
         */
        private static String optionalValue(Map<String, Integer> index, String[] row, String header) {
            Integer column = index.get(header);
            if (column == null || column.intValue() >= row.length) {
                return "";
            }
            String value = row[column.intValue()];
            return value == null ? "" : value.trim();
        }

        /**
         * Normalizes a header cell for case-insensitive lookup.
         *
         * @param header raw header cell
         * @return normalized header key
         */
        private static String normalizeHeader(String header) {
            return header == null ? "" : header.trim().toLowerCase(Locale.ROOT);
        }
    }
}
