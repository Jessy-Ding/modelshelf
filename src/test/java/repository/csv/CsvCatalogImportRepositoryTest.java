package repository.csv;

import model.Catalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.RepositoryException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests Csv Catalog Import Repository behavior.
 */
class CsvCatalogImportRepositoryTest {

    private final CsvCatalogImportRepository repository = new CsvCatalogImportRepository();

    @TempDir
    Path tempDir;

    /**
     * Verifies that catalog CSV imports preserve semantic content.
     */
    @Test
    void catalogCsvImportPreservesSemanticContent() throws IOException {
        Path path = tempDir.resolve("catalog.csv");
        Files.writeString(path, """
                id,name,assetType,category,taskType,modality,license,difficulty,releaseYear,organization,sizeLabel,description,impactNote,sourceLink,thumbnailPath,tags
                user-rag-eval-suite,User RAG Eval Suite,BENCHMARK,NLP,REASONING_EVALUATION,TEXT,OPEN,INTERMEDIATE,2025,Local Research Group,Benchmark Pack,Imported benchmark suite,Useful for local comparison,https://example.com/rag,,rag;evaluation;benchmark
                """);

        Catalog catalog = repository.loadCatalog(path.toString());

        assertEquals(1, catalog.getAllItems().size());
        assertEquals("User RAG Eval Suite", catalog.getById("user-rag-eval-suite").getName());
        assertEquals("Local Research Group", catalog.getById("user-rag-eval-suite").getOrganization());
        assertEquals(3, catalog.getById("user-rag-eval-suite").getTags().size());
    }

    /**
     * Verifies that missing required catalog CSV columns fail clearly.
     */
    @Test
    void missingRequiredCatalogCsvColumnFailsClearly() throws IOException {
        Path path = tempDir.resolve("catalog.csv");
        Files.writeString(path, """
                id,name,assetType,category,taskType,modality,license,difficulty
                user-rag-eval-suite,User RAG Eval Suite,BENCHMARK,NLP,REASONING_EVALUATION,TEXT,OPEN,INTERMEDIATE
                """);

        assertThrows(RepositoryException.class, () -> repository.loadCatalog(path.toString()));
    }

    /**
     * Verifies that invalid enum values fail clearly during CSV import.
     */
    @Test
    void invalidEnumValueFailsClearly() throws IOException {
        Path path = tempDir.resolve("catalog.csv");
        Files.writeString(path, """
                id,name,assetType,category,taskType,modality,license,difficulty,releaseYear
                user-rag-eval-suite,User RAG Eval Suite,NOT_A_TYPE,NLP,REASONING_EVALUATION,TEXT,OPEN,INTERMEDIATE,2025
                """);

        assertThrows(RepositoryException.class, () -> repository.loadCatalog(path.toString()));
    }
}
