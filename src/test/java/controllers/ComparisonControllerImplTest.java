package controllers;

import model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import service.ComparisonService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests Comparison Controller Impl behavior.
 */
class ComparisonControllerImplTest {

    private ComparisonControllerImpl controller;
    private Catalog catalog;
    private AtomicReference<List<String>> displayedSelection;
    private AtomicReference<List<CatalogItem>> displayedComparison;
    private AtomicReference<String> displayedError;

    /**
     * Initializes the shared fixtures used by the test cases in this class.
     */
    @BeforeEach
    void setUp() {
        CatalogItem gpt4 = item("gpt4", "GPT-4", ItemCategory.NLP, 2023);
        CatalogItem bert = item("bert", "BERT", ItemCategory.NLP, 2018);
        CatalogItem resnet = item("resnet", "ResNet-50", ItemCategory.COMPUTER_VISION, 2015);
        CatalogItem imagenet = item("imagenet", "ImageNet", ItemCategory.COMPUTER_VISION, 2009);

        catalog = new Catalog(List.of(gpt4, bert, resnet, imagenet));

        controller = new ComparisonControllerImpl(
                new ComparisonService(), catalog, new HashMap<>());

        displayedSelection = new AtomicReference<>(List.of());
        displayedComparison = new AtomicReference<>(List.of());
        displayedError = new AtomicReference<>("");

        controller.setSelectionPresenter(displayedSelection::set);
        controller.setComparisonPresenter(displayedComparison::set);
        controller.setErrorPresenter(displayedError::set);
    }

    /**
     * Verifies that add item updates selection presenter.
     */
    @Test
    void addItemUpdatesSelectionPresenter() {
        controller.addItemToComparison("gpt4");
        assertEquals(List.of("gpt4"), displayedSelection.get());
    }

    /**
     * Verifies that add multiple items updates presenter.
     */
    @Test
    void addMultipleItemsUpdatesPresenter() {
        controller.addItemToComparison("gpt4");
        controller.addItemToComparison("bert");
        assertEquals(List.of("gpt4", "bert"), displayedSelection.get());
    }

    @Test
    void duplicateAndMissingItemsExplainTheProblemWithoutUsingSelectionSlots() {
        controller.addItemToComparison("bert");
        controller.addItemToComparison("bert");
        assertTrue(displayedError.get().contains("already"));
        controller.addItemToComparison("missing");
        assertTrue(displayedError.get().contains("catalog"));
        assertEquals(List.of("bert"), controller.getSelection().getItemIds());
    }

    @Test
    void replacingCatalogPrunesDeletedItemsAndUpdatesComparison() {
        controller.addItemToComparison("bert");
        controller.addItemToComparison("gpt4");
        controller.addItemToComparison("resnet");
        controller.setCatalog(new Catalog(List.of(catalog.getById("bert"), catalog.getById("resnet"))));
        assertEquals(List.of("bert", "resnet"), displayedSelection.get());
        assertEquals(List.of("bert", "resnet"), displayedComparison.get().stream().map(CatalogItem::getId).toList());
    }

    /**
     * Verifies that add fifth item shows error.
     */
    @Test
    void addFifthItemShowsError() {
        controller.addItemToComparison("gpt4");
        controller.addItemToComparison("bert");
        controller.addItemToComparison("resnet");
        controller.addItemToComparison("imagenet");
        CatalogItem extra = item("extra", "Extra", ItemCategory.OTHER, 2024);
        List<CatalogItem> all = catalog.getAllItems();
        all.add(extra);
        controller.setCatalog(new Catalog(all));
        controller.addItemToComparison("extra");
        assertTrue(displayedError.get().contains("Remove"));
        assertEquals(4, controller.getSelection().size());
    }

    /**
     * Verifies that remove item updates presenter.
     */
    @Test
    void removeItemUpdatesPresenter() {
        controller.addItemToComparison("gpt4");
        controller.addItemToComparison("bert");
        controller.removeItemFromComparison("gpt4");
        assertEquals(List.of("bert"), displayedSelection.get());
    }

    /**
     * Verifies that clear updates presenter.
     */
    @Test
    void clearUpdatesPresenter() {
        controller.addItemToComparison("gpt4");
        controller.addItemToComparison("bert");
        controller.clearComparison();
        assertTrue(displayedSelection.get().isEmpty());
    }

    /**
     * Verifies that show comparison pushes items to presenter.
     */
    @Test
    void showComparisonPushesItemsToPresenter() {
        controller.addItemToComparison("gpt4");
        controller.addItemToComparison("bert");
        controller.showComparison();
        assertEquals(2, displayedComparison.get().size());
        assertEquals("gpt4", displayedComparison.get().get(0).getId());
        assertEquals("bert", displayedComparison.get().get(1).getId());
    }

    /**
     * Verifies that show comparison with too few items shows error.
     */
    @Test
    void showComparisonWithTooFewItemsShowsError() {
        controller.addItemToComparison("gpt4");
        controller.showComparison();
        assertFalse(displayedError.get().isEmpty());
    }

    /**
     * Verifies that show comparison with empty selection shows error.
     */
    @Test
    void showComparisonWithEmptySelectionShowsError() {
        controller.showComparison();
        assertFalse(displayedError.get().isEmpty());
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
