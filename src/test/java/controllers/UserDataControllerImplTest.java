package controllers;

import model.AssetType;
import model.Catalog;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import model.ItemStatus;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import repository.UserDataRepository;
import service.UserDataService;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests User Data Controller Impl behavior.
 */
class UserDataControllerImplTest {

    /**
     * Verifies that save item data updates in memory state and repository.
     */
    @Test
    void saveItemDataUpdatesInMemoryStateAndRepository() {
        InMemoryUserDataRepository repository = new InMemoryUserDataRepository();
        UserDataControllerImpl controller = new UserDataControllerImpl(
                new UserDataService(repository),
                catalog(),
                Map.of());
        controller.setSavePath("user-data.json");

        controller.saveItemData("bert", "useful baseline", 4, "useful");

        UserItemData saved = controller.getUserDataByItemId().get("bert");
        assertEquals("useful baseline", saved.getNotes());
        assertEquals(4, saved.getPersonalRating());
        assertEquals(ItemStatus.USEFUL, saved.getStatus());
        assertEquals(saved.getNotes(), repository.saved.get("bert").getNotes());
    }

    /**
     * Verifies that load item data for edit provides existing or default value.
     */
    @Test
    void loadItemDataForEditProvidesExistingOrDefaultValue() {
        UserItemData existing = new UserItemData("bert", "memo", ItemStatus.IN_PROGRESS, 3, Set.of("vision"));
        UserDataControllerImpl controller = new UserDataControllerImpl(
                new UserDataService(new InMemoryUserDataRepository()),
                catalog(),
                Map.of("bert", existing));
        AtomicReference<UserItemData> presented = new AtomicReference<>();
        controller.setEditPresenter(presented::set);

        controller.loadItemDataForEdit("bert");

        assertEquals(existing, presented.get());
    }

    /**
     * Verifies that load all replaces current state from repository.
     */
    @Test
    void loadAllReplacesCurrentStateFromRepository() {
        InMemoryUserDataRepository repository = new InMemoryUserDataRepository();
        repository.saved = Map.of("bert", new UserItemData("bert", "memo", ItemStatus.USEFUL, 5, Set.of()));
        UserDataControllerImpl controller = new UserDataControllerImpl(
                new UserDataService(repository),
                catalog(),
                Map.of());

        controller.loadAll("ignored.json");

        assertEquals(1, controller.getUserDataByItemId().size());
        assertEquals("memo", controller.getUserDataByItemId().get("bert").getNotes());
    }

    /**
     * Creates a catalog fixture for the current test scenario.
     * @return value produced by this helper method
     */
    private Catalog catalog() {
        return new Catalog(List.of(item("bert"), item("vit")));
    }

    /**
     * Creates a catalog-item fixture for the current test scenario.
     * @param id input used by this helper method
     * @return value produced by this helper method
     */
    private CatalogItem item(String id) {
        return new CatalogItem.Builder()
                .id(id)
                .name(id.toUpperCase())
                .assetType(AssetType.MODEL)
                .category(ItemCategory.NLP)
                .taskType("TEXT_CLASSIFICATION")
                .modality("TEXT")
                .license("MIT")
                .difficulty(DifficultyLevel.BEGINNER)
                .releaseYear(2024)
                .description(id)
                .build();
    }

    /**
     * In-memory test double for User Data Repository used by this test suite.
     */
    private static final class InMemoryUserDataRepository implements UserDataRepository {
        private Map<String, UserItemData> saved = Map.of();

        @Override
        public Map<String, UserItemData> loadUserData(String path) {
            return saved;
        }

        /**
         * Records or accepts user-data writes for the surrounding test scenario.
         * @param userDataByItemId input used by this helper method
         * @param path input used by this helper method
         */
        @Override
        public void saveUserData(Map<String, UserItemData> userDataByItemId, String path) {
            this.saved = Map.copyOf(userDataByItemId);
        }
    }
}
