package service;

import model.AssetType;
import model.Catalog;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import model.SavedList;
import model.SavedListEntry;
import org.junit.jupiter.api.Test;
import repository.ListExportRepository;
import repository.ListRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests List Service behavior.
 */
class ListServiceTest {

    /**
     * Verifies that create list rejects duplicate names ignoring case.
     */
    @Test
    void createListRejectsDuplicateNamesIgnoringCase() {
        ListService service = new ListService(new InMemoryListRepository(), new RecordingExportRepository());

        assertThrows(IllegalArgumentException.class, () ->
                service.createList("study", List.of(new SavedList("existing", "Study", List.of()))));
    }

    /**
     * Verifies that load lists reports missing catalog references.
     */
    @Test
    void loadListsReportsMissingCatalogReferences() {
        SavedList list = new SavedList("study", "Study", List.of(
                new SavedListEntry("bert", "", 0),
                new SavedListEntry("missing-item", "", 1)
        ));
        InMemoryListRepository repository = new InMemoryListRepository();
        repository.lists = List.of(list);
        ListService service = new ListService(repository, new RecordingExportRepository());
        Catalog catalog = new Catalog(List.of(item("bert")));

        LoadReport<List<SavedList>> result = service.loadLists("ignored", catalog);

        assertEquals(1, result.getData().size());
        assertEquals(1, result.getWarnings().size());
        assertEquals(LoadWarning.CODE_MISSING_LIST_REFERENCE, result.getWarnings().get(0).getCode());
        assertEquals("missing-item", result.getWarnings().get(0).getSubjectId());
        assertTrue(result.getWarnings().get(0).getMessage().contains("missing-item"));
    }

    /**
     * Verifies that load lists without missing references has no warnings.
     */
    @Test
    void loadListsWithoutMissingReferencesHasNoWarnings() {
        SavedList list = new SavedList("study", "Study", List.of(
                new SavedListEntry("bert", "", 0)
        ));
        InMemoryListRepository repository = new InMemoryListRepository();
        repository.lists = List.of(list);
        ListService service = new ListService(repository, new RecordingExportRepository());
        Catalog catalog = new Catalog(List.of(item("bert")));

        LoadReport<List<SavedList>> result = service.loadLists("ignored", catalog);

        assertEquals(1, result.getData().size());
        assertTrue(result.getWarnings().isEmpty());
    }

    /**
     * Verifies that export delegates to repository contract.
     */
    @Test
    void exportDelegatesToRepositoryContract() {
        RecordingExportRepository exportRepository = new RecordingExportRepository();
        ListService service = new ListService(new InMemoryListRepository(), exportRepository);
        SavedList list = new SavedList("study", "Study", List.of());
        Catalog catalog = new Catalog(List.of(item("bert")));

        service.exportListToCsv(list, catalog, Map.of(), "out.csv");

        assertEquals("out.csv", exportRepository.lastPath);
        assertEquals("Study", exportRepository.lastListName);
    }

    /**
     * Verifies that add item rejects unknown catalog item ids.
     */
    @Test
    void addItemRejectsUnknownCatalogItemIds() {
        ListService service = new ListService(new InMemoryListRepository(), new RecordingExportRepository());
        SavedList list = new SavedList("Study");
        Catalog catalog = new Catalog(List.of(item("bert")));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.addItem(list, catalog, "missing"));

        assertTrue(exception.getMessage().contains("missing"));
    }

    /**
     * Verifies that constructor rejects null dependencies.
     */
    @Test
    void constructorRejectsNullDependencies() {
        assertThrows(NullPointerException.class, () -> new ListService(null, new RecordingExportRepository()));
        assertThrows(NullPointerException.class, () -> new ListService(new InMemoryListRepository(), null));
    }

    /**
     * Creates a catalog-item fixture for the current test scenario.
     * @param id input used by this helper method
     * @return value produced by this helper method
     */
    private CatalogItem item(String id) {
        return new CatalogItem.Builder()
                .id(id)
                .name("BERT")
                .assetType(AssetType.MODEL)
                .category(ItemCategory.NLP)
                .taskType("TEXT_CLASSIFICATION")
                .modality("TEXT")
                .license("MIT")
                .difficulty(DifficultyLevel.INTERMEDIATE)
                .releaseYear(2020)
                .tags(Set.of("nlp"))
                .build();
    }

    /**
     * In-memory test double for List Repository used by this test suite.
     */
    private static class InMemoryListRepository implements ListRepository {
        private List<SavedList> lists = new ArrayList<>();

        /**
         * Returns the in-memory saved-list snapshot maintained by this test double.
         * @param path input used by this helper method
         * @return value produced by this helper method
         */
        @Override
        public List<SavedList> loadLists(String path) {
            return lists;
        }

        /**
         * Records the saved lists passed to this test double so assertions can inspect them.
         * @param lists input used by this helper method
         * @param path input used by this helper method
         */
        @Override
        public void saveLists(List<SavedList> lists, String path) {
            this.lists = List.copyOf(lists);
        }
    }

    /**
     * Recording test double for Export Repository that captures calls for assertions.
     */
    private static class RecordingExportRepository implements ListExportRepository {
        private String lastPath;
        private String lastListName;

        /**
         * Captures export arguments without performing any external file output.
         * @param list input used by this helper method
         * @param catalog input used by this helper method
         * @param userDataByItemId input used by this helper method
         * @param path input used by this helper method
         */
        @Override
        public void exportList(SavedList list, Catalog catalog, Map<String, model.UserItemData> userDataByItemId, String path) {
            this.lastPath = path;
            this.lastListName = list.getName();
        }
    }
}
