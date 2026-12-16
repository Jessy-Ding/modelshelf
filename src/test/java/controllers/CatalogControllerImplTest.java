package controllers;

import model.AssetType;
import model.CatalogItem;
import model.DifficultyLevel;
import model.FilterCriteria;
import model.ItemCategory;
import model.ItemStatus;
import model.SortOption;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import service.CatalogService;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests Catalog Controller Impl behavior.
 */
class CatalogControllerImplTest {

    /**
     * Verifies that search and presenter expose filtered ids.
     */
    @Test
    void searchAndPresenterExposeFilteredIds() {
        CatalogControllerImpl controller = new CatalogControllerImpl(
                new CatalogService(),
                List.of(
                        item("bert", "BERT", ItemCategory.NLP, 2018),
                        item("vit", "ViT", ItemCategory.COMPUTER_VISION, 2021)),
                Map.of());
        AtomicReference<List<String>> displayed = new AtomicReference<>(List.of());
        controller.setItemListPresenter(displayed::set);

        controller.search("bert");

        assertEquals(List.of("bert"), displayed.get());
    }

    /**
     * Verifies that select item passes catalog and user data to presenter.
     */
    @Test
    void selectItemPassesCatalogAndUserDataToPresenter() {
        CatalogItem bert = item("bert", "BERT", ItemCategory.NLP, 2018);
        UserItemData userData = new UserItemData("bert", "solid", ItemStatus.USEFUL, 5, Set.of("fav"));
        CatalogControllerImpl controller = new CatalogControllerImpl(
                new CatalogService(),
                List.of(bert),
                Map.of("bert", userData));
        AtomicReference<CatalogItem> selectedItem = new AtomicReference<>();
        AtomicReference<UserItemData> selectedUserData = new AtomicReference<>();
        controller.setSelectionPresenter((item, data) -> {
            selectedItem.set(item);
            selectedUserData.set(data);
        });

        controller.selectItem("bert");

        assertEquals(bert, selectedItem.get());
        assertEquals(userData, selectedUserData.get());
    }

    /**
     * Verifies that select item rejects unknown id.
     */
    @Test
    void selectItemRejectsUnknownId() {
        CatalogControllerImpl controller = new CatalogControllerImpl(
                new CatalogService(),
                List.of(item("bert", "BERT", ItemCategory.NLP, 2018)),
                Map.of());

        assertThrows(IllegalArgumentException.class, () -> controller.selectItem("missing"));
    }

    /**
     * Verifies that current results use configured filter and sort.
     */
    @Test
    void currentResultsUseConfiguredFilterAndSort() {
        CatalogControllerImpl controller = new CatalogControllerImpl(
                new CatalogService(),
                List.of(
                        item("bert", "BERT", ItemCategory.NLP, 2018),
                        item("vit", "ViT", ItemCategory.COMPUTER_VISION, 2021)),
                Map.of());
        controller.setFilter(new FilterCriteria.Builder().category(ItemCategory.COMPUTER_VISION).build());
        controller.setSort(SortOption.YEAR_DESC);

        List<CatalogItem> results = controller.getCurrentResults();

        assertEquals(List.of("vit"), results.stream().map(CatalogItem::getId).toList());
    }

    /**
     * Verifies that replacing catalog items refreshes the visible presenter output.
     */
    @Test
    void replacingCatalogItemsRefreshesPresenterOutput() {
        CatalogControllerImpl controller = new CatalogControllerImpl(
                new CatalogService(),
                List.of(item("bert", "BERT", ItemCategory.NLP, 2018)),
                Map.of());
        AtomicReference<List<String>> displayed = new AtomicReference<>(List.of());
        controller.setItemListPresenter(displayed::set);

        controller.setCatalogItems(List.of(
                item("clip", "CLIP", ItemCategory.MULTIMODAL, 2021),
                item("whisper", "Whisper", ItemCategory.AUDIO, 2022)));

        assertEquals(List.of("clip", "whisper"), displayed.get());
    }

    /**
     * Creates a catalog-item fixture for the current test scenario.
     * @param id input used by this helper method
     * @param name input used by this helper method
     * @param category input used by this helper method
     * @param year input used by this helper method
     * @return value produced by this helper method
     */
    private CatalogItem item(String id, String name, ItemCategory category, int year) {
        return new CatalogItem.Builder()
                .id(id)
                .name(name)
                .assetType(AssetType.MODEL)
                .category(category)
                .taskType("TEXT_CLASSIFICATION")
                .modality("TEXT")
                .license("MIT")
                .difficulty(DifficultyLevel.BEGINNER)
                .releaseYear(year)
                .description(name)
                .build();
    }
}
