package service;

import model.AssetType;
import model.Catalog;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import model.ItemStatus;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import repository.UserDataRepository;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests User Data Service behavior.
 */
class UserDataServiceTest {

    /**
     * Verifies that load all filters unknown catalog item ids and reports warnings.
     */
    @Test
    void loadAllFiltersUnknownCatalogItemIdsAndReportsWarnings() {
        UserDataRepository repository = new InMemoryUserDataRepository(Map.of(
                "bert", new UserItemData("bert", "", ItemStatus.USEFUL, 5, Set.of("nlp")),
                "missing", new UserItemData("missing", "", ItemStatus.TO_EXPLORE, 0, Set.of())
        ));
        UserDataService service = new UserDataService(repository);
        Catalog catalog = new Catalog(java.util.List.of(item("bert")));

        LoadReport<Map<String, UserItemData>> result = service.loadAll("ignored", catalog);

        assertEquals(1, result.getData().size());
        assertTrue(result.getData().containsKey("bert"));
        assertEquals(1, result.getWarnings().size());
        assertEquals(LoadWarning.CODE_MISSING_USER_DATA_REFERENCE, result.getWarnings().get(0).getCode());
        assertEquals("missing", result.getWarnings().get(0).getSubjectId());
        assertTrue(result.getWarnings().get(0).getMessage().contains("missing"));
    }

    /**
     * Verifies that load all preserves known items without warnings.
     */
    @Test
    void loadAllPreservesKnownItemsWithoutWarnings() {
        UserDataRepository repository = new InMemoryUserDataRepository(Map.of(
                "bert", new UserItemData("bert", "", ItemStatus.USEFUL, 5, Set.of("nlp"))
        ));
        UserDataService service = new UserDataService(repository);
        Catalog catalog = new Catalog(java.util.List.of(item("bert")));

        LoadReport<Map<String, UserItemData>> result = service.loadAll("ignored", catalog);

        assertEquals(1, result.getData().size());
        assertTrue(result.getWarnings().isEmpty());
    }

    /**
     * Verifies that update operations reject unknown catalog item ids.
     */
    @Test
    void updateOperationsRejectUnknownCatalogItemIds() {
        UserDataService service = new UserDataService(new InMemoryUserDataRepository(Map.of()));
        Catalog catalog = new Catalog(java.util.List.of(item("bert")));

        IllegalArgumentException notesError = org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> service.updateNotes(Map.of(), catalog, "missing", "notes"));
        IllegalArgumentException saveError = org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> service.saveAll(Map.of("missing", new UserItemData("missing", "", ItemStatus.TO_EXPLORE, 0, Set.of())),
                        catalog,
                        "ignored"));

        assertTrue(notesError.getMessage().contains("missing"));
        assertTrue(saveError.getMessage().contains("missing"));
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
                .build();
    }

    /**
     * In-memory test double for User Data Repository used by this test suite.
     */
    private record InMemoryUserDataRepository(Map<String, UserItemData> data) implements UserDataRepository {
        @Override
        public Map<String, UserItemData> loadUserData(String path) {
            return data;
        }

        /**
         * Records or accepts user-data writes for the surrounding test scenario.
         * @param userDataByItemId input used by this helper method
         * @param path input used by this helper method
         */
        @Override
        public void saveUserData(Map<String, UserItemData> userDataByItemId, String path) {
        }
    }
}
