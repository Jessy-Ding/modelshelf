package service;

import model.AssetType;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import model.ItemStatus;
import model.StatisticsSummary;
import model.StatisticsSummary.Dimension;
import model.UserItemData;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class StatisticsScopeTest {
    private static final CatalogItem FIRST = item("a", AssetType.MODEL, ItemCategory.NLP, 2021);
    private static final CatalogItem SECOND = item("b", AssetType.MODEL, ItemCategory.AUDIO, 2010);
    private static final CatalogItem THIRD = item("c", AssetType.DATASET, ItemCategory.NLP, 2021);
    private static final CatalogItem FOURTH = item("d", AssetType.MODEL, ItemCategory.NLP, 2020);
    private final StatisticsService service = new StatisticsService();

    @Test
    void joinsOnlySavedItemsInTheScopeAndExcludesZeroRatings() {
        var saved = Map.of(
                "a", data("a", 4, ItemStatus.USEFUL),
                "b", data("b", 0, ItemStatus.TO_EXPLORE),
                "c", data("c", 5, ItemStatus.ARCHIVED),
                "removed", data("removed", 1, ItemStatus.IN_PROGRESS));
        StatisticsSummary summary = service.buildSummary(List.of(FIRST, SECOND, FOURTH), saved);
        assertEquals(3, summary.getTotalItemCount());
        assertEquals(2, summary.getTrackedItemCount());
        assertEquals(1, summary.getRatedItemCount());
        assertEquals(4, summary.getAverageRating());
        assertEquals(Map.of(4, 1), summary.getCountsByRating());
        assertEquals(Map.of("USEFUL", 1, "TO_EXPLORE", 1), summary.getCountsByStatus());
        assertEquals(Map.of("MODEL", summary.getCountsByStatus()), summary.getStatusCountsByAssetType());
        StatisticsSummary none = service.buildSummary(List.of(), saved);
        assertEquals(0, none.getRatedItemCount());
        assertFalse(none.hasStatusData());
    }

    @Test
    void eachDimensionPreservesPopulationRatingSampleAndSum() {
        var saved = Map.of(
                "a", data("a", 4, ItemStatus.USEFUL),
                "b", data("b", 1, ItemStatus.ARCHIVED),
                "c", data("c", 5, ItemStatus.USEFUL));
        var summary = service.buildSummary(List.of(FIRST, SECOND, THIRD, FOURTH), saved);
        assertEquals(10.0 / 3, summary.getAverageRating());
        assertEquals(Map.of(2010, 1, 2020, 1, 2021, 2), summary.getCountsByReleaseYear());
        assertEquals(List.of(2010, 2020, 2021), List.copyOf(summary.getCountsByReleaseYear().keySet()));
        assertEquals(Map.of("MODEL", Map.of("USEFUL", 1, "ARCHIVED", 1),
                        "DATASET", Map.of("USEFUL", 1)), summary.getStatusCountsByAssetType());
        var nlp = summary.getGroups(Dimension.CATEGORY).get("NLP");
        assertEquals(3, nlp.count());
        assertEquals(2, nlp.rated());
        assertEquals(4.5, nlp.average());
        for (Dimension dimension : Dimension.values()) {
            var groups = summary.getGroups(dimension);
            assertEquals(4, groups.values().stream().mapToInt(StatisticsSummary.Group::count).sum());
            assertEquals(3, groups.values().stream().mapToInt(StatisticsSummary.Group::rated).sum());
            assertEquals(10, groups.values().stream().mapToLong(StatisticsSummary.Group::ratingSum).sum());
        }
    }

    @Test
    void tiesAreStableRegardlessOfCatalogOrderAndResultsAreSnapshots() {
        var value = data("a", 3, ItemStatus.IN_PROGRESS);
        var saved = Map.of("a", value);
        var summary = service.buildSummary(List.of(FIRST, SECOND), saved);
        var reversed = service.buildSummary(List.of(SECOND, FIRST), saved);
        assertEquals("AUDIO", summary.getTopCategory());
        assertEquals(summary.getTopCategory(), reversed.getTopCategory());
        assertTrue(summary.topCategories(-1).isEmpty());
        value.updateRating(1);
        assertEquals(3, summary.getAverageRating());
        assertThrows(UnsupportedOperationException.class,
                () -> summary.getStatusCountsByAssetType().get("MODEL").clear());
        assertThrows(UnsupportedOperationException.class, () -> summary.getGroups(Dimension.CATEGORY).clear());
        assertThrows(UnsupportedOperationException.class, () -> summary.getCountsByRating().clear());
    }

    @Test
    void countsOutsideTopFiveAreIncludedInCategoryTotals() {
        var items = new ArrayList<CatalogItem>();
        for (ItemCategory category : ItemCategory.values()) {
            items.add(item(category.name(), AssetType.MODEL, category, 2000));
        }
        var summary = service.buildSummary(items, Map.of());
        assertTrue(items.size() > 5);
        assertEquals(items.size(), summary.getCountsByCategory().values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(5, summary.topCategories(5).size());
    }

    private static CatalogItem item(String id, AssetType type, ItemCategory category, int year) {
        return new CatalogItem.Builder().id(id).name(id).assetType(type).category(category)
                .taskType("TEXT_CLASSIFICATION").modality("TEXT").license("OPEN")
                .difficulty(DifficultyLevel.BEGINNER).releaseYear(year).build();
    }

    private static UserItemData data(String id, int rating, ItemStatus status) {
        return new UserItemData(id, "", status, rating, Set.of());
    }
}
