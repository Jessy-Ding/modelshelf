package repository.json;

import model.AssetType;
import model.Catalog;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.RepositoryErrors;
import repository.RepositoryException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests Json Catalog Repository behavior.
 */
class JsonCatalogRepositoryTest {

    private final JsonCatalogRepository repository = new JsonCatalogRepository();

    @TempDir
    Path tempDir;

    /**
     * Verifies that missing catalog is startup error.
     */
    @Test
    void missingCatalogIsStartupError() {
        Path missing = tempDir.resolve("missing-catalog.json");

        assertThrows(RepositoryException.class, () -> repository.loadCatalog(missing.toString()));
    }

    @Test
    void malformedCatalogThrowsClearException() throws IOException {
        Path path = tempDir.resolve("catalog.json");
        Files.writeString(path, "{not-json");

        assertThrows(RepositoryException.class, () -> repository.loadCatalog(path.toString()));
    }

    @Test
    void catalogIgnoresExtraFieldsAndDefaultsOptionalFields() throws IOException {
        Path path = tempDir.resolve("catalog.json");
        Files.writeString(path, """
                {
                  "items": [
                    {
                      "id": "bert-base-uncased",
                      "name": "BERT Base Uncased",
                      "assetType": "MODEL",
                      "category": "NLP",
                      "taskType": "TEXT_CLASSIFICATION",
                      "modality": "TEXT",
                      "license": "MIT",
                      "difficulty": "INTERMEDIATE",
                      "releaseYear": 2018,
                      "extraField": "ignored"
                    }
                  ]
                }
                """);

        Catalog catalog = repository.loadCatalog(path.toString());

        assertEquals(1, catalog.getAllItems().size());
        assertEquals("", catalog.getById("bert-base-uncased").getDescription());
    }

    @Test
    void invalidControlledModalityFailsClearly() throws IOException {
        Path path = tempDir.resolve("catalog.json");
        Files.writeString(path, """
                {
                  "items": [
                    {
                      "id": "bert-base-uncased",
                      "name": "BERT Base Uncased",
                      "assetType": "MODEL",
                      "category": "NLP",
                      "taskType": "TEXT_CLASSIFICATION",
                      "modality": "NOT_A_MODALITY",
                      "license": "MIT",
                      "difficulty": "INTERMEDIATE",
                      "releaseYear": 2018
                    }
                  ]
                }
                """);

        RepositoryException exception = assertThrows(RepositoryException.class, () -> repository.loadCatalog(path.toString()));
        org.junit.jupiter.api.Assertions.assertTrue(
                exception.getMessage().startsWith("Repository error [" + RepositoryErrors.CODE_INVALID_VALUE + "]"));
    }

    @Test
    void invalidControlledLicenseFailsClearly() throws IOException {
        Path path = tempDir.resolve("catalog.json");
        Files.writeString(path, """
                {
                  "items": [
                    {
                      "id": "bert-base-uncased",
                      "name": "BERT Base Uncased",
                      "assetType": "MODEL",
                      "category": "NLP",
                      "taskType": "TEXT_CLASSIFICATION",
                      "modality": "TEXT",
                      "license": "NOT_A_LICENSE",
                      "difficulty": "INTERMEDIATE",
                      "releaseYear": 2018
                    }
                  ]
                }
                """);

        assertThrows(RepositoryException.class, () -> repository.loadCatalog(path.toString()));
    }

    @Test
    void invalidAssetTypeEnumFailsAsInvalidValue() throws IOException {
        Path path = tempDir.resolve("catalog.json");
        Files.writeString(path, """
                {
                  "items": [
                    {
                      "id": "bert-base-uncased",
                      "name": "BERT Base Uncased",
                      "assetType": "NOT_AN_ASSET_TYPE",
                      "category": "NLP",
                      "taskType": "TEXT_CLASSIFICATION",
                      "modality": "TEXT",
                      "license": "MIT",
                      "difficulty": "INTERMEDIATE",
                      "releaseYear": 2018
                    }
                  ]
                }
                """);

        RepositoryException exception = assertThrows(RepositoryException.class, () -> repository.loadCatalog(path.toString()));

        org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains(RepositoryErrors.CODE_INVALID_VALUE));
        org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains("assetType"));
    }

    @Test
    void invalidCategoryEnumFailsAsInvalidValue() throws IOException {
        Path path = tempDir.resolve("catalog.json");
        Files.writeString(path, """
                {
                  "items": [
                    {
                      "id": "bert-base-uncased",
                      "name": "BERT Base Uncased",
                      "assetType": "MODEL",
                      "category": "NOT_A_CATEGORY",
                      "taskType": "TEXT_CLASSIFICATION",
                      "modality": "TEXT",
                      "license": "MIT",
                      "difficulty": "INTERMEDIATE",
                      "releaseYear": 2018
                    }
                  ]
                }
                """);

        RepositoryException exception = assertThrows(RepositoryException.class, () -> repository.loadCatalog(path.toString()));

        org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains(RepositoryErrors.CODE_INVALID_VALUE));
        org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains("category"));
    }

    @Test
    void invalidDifficultyEnumFailsAsInvalidValue() throws IOException {
        Path path = tempDir.resolve("catalog.json");
        Files.writeString(path, """
                {
                  "items": [
                    {
                      "id": "bert-base-uncased",
                      "name": "BERT Base Uncased",
                      "assetType": "MODEL",
                      "category": "NLP",
                      "taskType": "TEXT_CLASSIFICATION",
                      "modality": "TEXT",
                      "license": "MIT",
                      "difficulty": "NOT_A_DIFFICULTY",
                      "releaseYear": 2018
                    }
                  ]
                }
                """);

        RepositoryException exception = assertThrows(RepositoryException.class, () -> repository.loadCatalog(path.toString()));

        org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains(RepositoryErrors.CODE_INVALID_VALUE));
        org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains("difficulty"));
    }

    @Test
    void invalidCanonicalTaskTypeFailsClearly() throws IOException {
        Path path = tempDir.resolve("catalog.json");
        Files.writeString(path, """
                {
                  "items": [
                    {
                      "id": "bert-base-uncased",
                      "name": "BERT Base Uncased",
                      "assetType": "MODEL",
                      "category": "NLP",
                      "taskType": "NOT_A_TASK_TYPE",
                      "modality": "TEXT",
                      "license": "MIT",
                      "difficulty": "INTERMEDIATE",
                      "releaseYear": 2018
                    }
                  ]
                }
                """);

        assertThrows(RepositoryException.class, () -> repository.loadCatalog(path.toString()));
    }

    /**
     * Verifies that saved catalog round trip preserves semantic content.
     */
    @Test
    void saveCatalogRoundTripPreservesSemanticContent() {
        Path path = tempDir.resolve("catalog.json");
        Catalog original = new Catalog(java.util.List.of(
                new CatalogItem.Builder()
                        .id("demo-user-model")
                        .name("Demo User Model")
                        .assetType(AssetType.MODEL)
                        .category(ItemCategory.NLP)
                        .taskType("TEXT_GENERATION")
                        .modality("TEXT")
                        .license("MIT")
                        .difficulty(DifficultyLevel.INTERMEDIATE)
                        .releaseYear(2025)
                        .organization("Independent Research")
                        .sizeLabel("7B")
                        .description("User-imported demo item")
                        .impactNote("For local experimentation")
                        .sourceLink("https://example.com/demo-user-model")
                        .thumbnailPath("")
                        .tags(java.util.Set.of("demo", "user"))
                        .build()
        ));

        repository.saveCatalog(original, path.toString());
        Catalog loaded = repository.loadCatalog(path.toString());

        assertEquals(1, loaded.getAllItems().size());
        CatalogItem item = loaded.getById("demo-user-model");
        assertEquals("Demo User Model", item.getName());
        assertEquals("Independent Research", item.getOrganization());
        assertEquals("TEXT_GENERATION", item.getTaskType());
    }
}
