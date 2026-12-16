package repository.csv;

import model.AssetType;
import model.Catalog;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import model.ItemStatus;
import model.SavedList;
import model.SavedListEntry;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests Csv List Export Repository behavior.
 */
class CsvListExportRepositoryTest {

    private final CsvListExportRepository repository = new CsvListExportRepository();

    @TempDir
    Path tempDir;

    @Test
    void exportListWritesContractColumns() throws IOException {
        SavedList list = new SavedList("study", "Study", List.of(
                new SavedListEntry("bert", "review", 0)
        ));
        Catalog catalog = new Catalog(List.of(
                new CatalogItem.Builder()
                        .id("bert")
                        .name("BERT")
                        .assetType(AssetType.MODEL)
                        .category(ItemCategory.NLP)
                        .taskType("TEXT_CLASSIFICATION")
                        .modality("TEXT")
                        .license("MIT")
                        .difficulty(DifficultyLevel.INTERMEDIATE)
                        .releaseYear(2018)
                        .build()
        ));
        Path output = tempDir.resolve("list.csv");

        repository.exportList(list, catalog, Map.of(
                "bert", new UserItemData("bert", "great", ItemStatus.USEFUL, 5, Set.of("nlp"))
        ), output.toString());

        String csv = Files.readString(output).replace("\"", "");
        assertTrue(csv.contains("listName,itemId,name,category,taskType,modality,license,releaseYear,memo,rank,personalRating,status"));
        assertTrue(csv.contains("Study,bert,BERT,NLP,TEXT_CLASSIFICATION,TEXT,MIT,2018,review,0,5,USEFUL"));
    }

    @Test
    void exportEmptyListStillWritesHeader() throws IOException {
        SavedList list = new SavedList("study", "Study", List.of());
        Catalog catalog = new Catalog(List.of());
        Path output = tempDir.resolve("empty.csv");

        repository.exportList(list, catalog, Map.of(), output.toString());

        String csv = Files.readString(output).replace("\"", "").trim();
        assertEquals("listName,itemId,name,category,taskType,modality,license,releaseYear,memo,rank,personalRating,status", csv);
    }

    @Test
    void exportHandlesMissingCatalogItemAndEscapesMemo() throws IOException {
        SavedList list = new SavedList("study", "Study", List.of(
                new SavedListEntry("missing", "quoted, memo", 0)
        ));
        Catalog catalog = new Catalog(List.of());
        Path output = tempDir.resolve("missing.csv");

        repository.exportList(list, catalog, Map.of(), output.toString());

        String csv = Files.readString(output);
        assertTrue(csv.contains("\"quoted, memo\""));
        assertTrue(csv.contains("missing"));
        assertTrue(csv.contains("TO_EXPLORE"));
    }

    @Test
    void exportKeepsFormulaLikeNamesAndNotesAsText() throws IOException {
        SavedList list = new SavedList("example", "=1+1", List.of(new SavedListEntry("one", "+2", 0)));
        Path file = tempDir.resolve("example.csv");
        repository.exportList(list, new Catalog(List.of()), Map.of(), file.toString());
        String text = Files.readString(file);
        assertTrue(text.contains("'=1+1"));
        assertTrue(text.contains("'+2"));
    }
}
