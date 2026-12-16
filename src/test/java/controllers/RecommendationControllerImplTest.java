package controllers;

import model.AssetType;
import model.CatalogItem;
import model.ComparisonSelection;
import model.DifficultyLevel;
import model.ItemCategory;
import model.ItemStatus;
import model.RecommendationSummary;
import model.SavedList;
import model.SavedListEntry;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import service.RecommendationService;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationControllerImplTest {
    private final RecommendationControllerImpl controller = new RecommendationControllerImpl(
            new RecommendationService(), List.of(item("a"), item("b"), item("c")), null);

    @Test
    void refreshReadsLiveListAndComparisonAndPublishesNewPicks() {
        var active = new AtomicReference<SavedList>();
        var comparison = new ComparisonSelection();
        controller.setContext(active::get, () -> comparison);
        var captured = new AtomicReference<RecommendationSummary>();
        controller.setRecommendationPresenter(captured::set);

        controller.refreshRecommendations();
        assertEquals(List.of("a", "b", "c"), captured.get().getRecommendedItemIds());

        active.set(new SavedList("reading"));
        active.get().addEntry(new SavedListEntry("a", "", 0));
        comparison.addItem("a");
        comparison.addItem("b");
        controller.refreshRecommendations();
        assertEquals(List.of("c"), captured.get().getRecommendedItemIds());
        assertEquals(2, captured.get().getExcludedSelectionCount());

        comparison.clear();
        active.set(null);
        controller.refreshRecommendations();
        assertEquals(List.of("a", "b", "c"), captured.get().getRecommendedItemIds());
    }

    @Test
    void ratingsAndCatalogReplacementsAffectNextRefresh() {
        assertTrue(controller.getCurrentRecommendations().isFallbackUsed());
        controller.setUserData(Map.of("a", new UserItemData("a", "", ItemStatus.USEFUL, 5, Set.of())));
        var afterEdit = controller.getCurrentRecommendations();
        assertFalse(afterEdit.isFallbackUsed());
        assertEquals(List.of("b", "c"), afterEdit.getRecommendedItemIds());

        controller.setCatalogItems(List.of(item("d")));
        var afterImport = controller.getCurrentRecommendations();
        assertTrue(afterImport.isFallbackUsed());
        assertEquals(List.of("d"), afterImport.getRecommendedItemIds());
        assertEquals(0, afterImport.getExcludedTrackedItemCount());
    }

    @Test
    void missingSourcesAndPresenterHaveSafeEmptyDefaults() {
        controller.setCatalogItems(null);
        controller.setUserData(null);
        controller.setRecommendationPresenter(null);
        assertDoesNotThrow(controller::refreshRecommendations);
        assertTrue(controller.getCurrentRecommendations().getPicks().isEmpty());
    }

    private static CatalogItem item(String id) {
        return new CatalogItem.Builder().id(id).name(id).assetType(AssetType.MODEL)
                .category(ItemCategory.NLP).taskType("TEXT_CLASSIFICATION").modality("TEXT")
                .license("OPEN").difficulty(DifficultyLevel.BEGINNER).releaseYear(2020).build();
    }
}
