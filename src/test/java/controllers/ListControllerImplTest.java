package controllers;

import model.AssetType;
import model.Catalog;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import model.SavedList;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import repository.ListExportRepository;
import repository.ListRepository;
import service.ListService;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests List Controller Impl behavior.
 */
class ListControllerImplTest {

    /**
     * Verifies that create and add selected item updates active list and view.
     */
    @Test
    void createAndAddSelectedItemUpdatesActiveListAndView() {
        InMemoryListRepository repository = new InMemoryListRepository();
        ListControllerImpl controller = new ListControllerImpl(
                new ListService(repository, new NoOpExportRepository()),
                catalog(),
                Map.of(),
                List.of());
        controller.setSelectedItemId("bert");
        AtomicReference<String> listName = new AtomicReference<>();
        AtomicReference<List<String>> entries = new AtomicReference<>(List.of());
        controller.setListPresenter((name, items) -> {
            listName.set(name);
            entries.set(items);
        });

        controller.createNewList("Study");
        controller.addSelectedItemToList();

        assertEquals("Study", controller.getActiveList().getName());
        assertTrue(controller.getActiveList().containsItem("bert"));
        assertEquals("Study", listName.get());
        assertEquals(List.of("bert - BERT"), entries.get());
    }

    /**
     * Verifies that save current list persists using configured path.
     */
    @Test
    void saveCurrentListPersistsUsingConfiguredPath() {
        InMemoryListRepository repository = new InMemoryListRepository();
        ListControllerImpl controller = new ListControllerImpl(
                new ListService(repository, new NoOpExportRepository()),
                catalog(),
                Map.of(),
                List.of());
        controller.createNewList("Study");
        controller.setSelectedItemId("bert");
        controller.addSelectedItemToList();
        controller.setSavePath("lists.json");

        controller.saveCurrentList();

        assertEquals("lists.json", repository.lastSavePath);
        assertEquals(1, repository.savedLists.size());
        assertEquals("Study", repository.savedLists.get(0).getName());
    }

    /**
     * Verifies that add selected item requires selection.
     */
    @Test
    void addSelectedItemRequiresSelection() {
        ListControllerImpl controller = new ListControllerImpl(
                new ListService(new InMemoryListRepository(), new NoOpExportRepository()),
                catalog(),
                Map.of(),
                List.of());
        controller.createNewList("Study");

        assertThrows(IllegalStateException.class, controller::addSelectedItemToList);
    }

    /**
     * Verifies that load list replaces controller state.
     */
    @Test
    void loadListReplacesControllerState() {
        InMemoryListRepository repository = new InMemoryListRepository();
        SavedList seeded = new SavedList("Study");
        seeded.addEntry(new model.SavedListEntry("bert", "", 0));
        repository.savedLists = List.of(seeded);
        ListControllerImpl controller = new ListControllerImpl(
                new ListService(repository, new NoOpExportRepository()),
                catalog(),
                Map.of("bert", new UserItemData("bert", "", model.ItemStatus.TO_EXPLORE, 0, Set.of())),
                List.of());

        controller.loadList("ignored.json");

        assertEquals(1, controller.getSavedLists().size());
        assertEquals("Study", controller.getActiveList().getName());
    }

    /**
     * Verifies that CSV export uses the configured export path instead of a controller-owned global path.
     */
    @Test
    void exportCurrentListUsesConfiguredExportPath() {
        RecordingExportRepository exportRepository = new RecordingExportRepository();
        ListControllerImpl controller = new ListControllerImpl(
                new ListService(new InMemoryListRepository(), exportRepository),
                catalog(),
                Map.of(),
                List.of());
        controller.createNewList("Study");
        controller.setSelectedItemId("bert");
        controller.addSelectedItemToList();
        controller.setExportPath("lists-export.csv");

        controller.exportCurrentListToCsv();

        assertEquals("lists-export.csv", exportRepository.lastPath);
        assertEquals("Study", exportRepository.lastList.getName());
    }

    /**
     * Creates a catalog fixture for the current test scenario.
     * @return value produced by this helper method
     */
    private Catalog catalog() {
        return new Catalog(List.of(item("bert", "BERT"), item("vit", "ViT")));
    }

    /**
     * Creates a catalog-item fixture for the current test scenario.
     * @param id input used by this helper method
     * @param name input used by this helper method
     * @return value produced by this helper method
     */
    private CatalogItem item(String id, String name) {
        return new CatalogItem.Builder()
                .id(id)
                .name(name)
                .assetType(AssetType.MODEL)
                .category(ItemCategory.NLP)
                .taskType("TEXT_CLASSIFICATION")
                .modality("TEXT")
                .license("MIT")
                .difficulty(DifficultyLevel.BEGINNER)
                .releaseYear(2024)
                .description(name)
                .build();
    }

    /**
     * In-memory test double for List Repository used by this test suite.
     */
    private static final class InMemoryListRepository implements ListRepository {
        private List<SavedList> savedLists = List.of();
        private String lastSavePath;

        /**
         * Returns the in-memory saved-list snapshot maintained by this test double.
         * @param path input used by this helper method
         * @return value produced by this helper method
         */
        @Override
        public List<SavedList> loadLists(String path) {
            return savedLists;
        }

        /**
         * Records the saved lists passed to this test double so assertions can inspect them.
         * @param lists input used by this helper method
         * @param path input used by this helper method
         */
        @Override
        public void saveLists(List<SavedList> lists, String path) {
            this.savedLists = List.copyOf(lists);
            this.lastSavePath = path;
        }
    }

    /**
     * No-op test double for Export Repository used when export side effects are irrelevant.
     */
    private static final class NoOpExportRepository implements ListExportRepository {
        /**
         * Captures export arguments without performing any external file output.
         * @param list input used by this helper method
         * @param catalog input used by this helper method
         * @param userDataByItemId input used by this helper method
         * @param path input used by this helper method
         */
        @Override
        public void exportList(SavedList list, Catalog catalog, Map<String, UserItemData> userDataByItemId, String path) {
        }
    }

    /**
     * Recording test double for Export Repository used to inspect export arguments.
     */
    private static final class RecordingExportRepository implements ListExportRepository {
        private SavedList lastList;
        private String lastPath;

        @Override
        public void exportList(SavedList list, Catalog catalog, Map<String, UserItemData> userDataByItemId, String path) {
            this.lastList = list;
            this.lastPath = path;
        }
    }
}
