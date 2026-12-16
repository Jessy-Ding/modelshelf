package service;

import model.AssetType;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import model.ItemStatus;
import model.StatisticsSummary;
import model.UserItemData;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests Statistics Service behavior.
 */
public class StatisticsServiceTest {

    /**
     * Verifies that buildSummary handles empty input correctly.
     */
    @Test
    public void testBuildSummary_emptyInput() {
        List<CatalogItem> items = List.of();
        Map<String, UserItemData> userData = new HashMap<>();

        StatisticsService service = new StatisticsService();
        StatisticsSummary summary = service.buildSummary(items, userData);

        assertEquals(0, summary.getTotalItemCount());
        assertEquals(0, summary.getRatedItemCount());
        assertEquals(0.0, summary.getAverageRating());
        assertEquals(0, summary.getCountsByAssetType().size());
        assertEquals(0, summary.getCountsByCategory().size());
        assertEquals(0, summary.getCountsByTaskType().size());
        assertEquals(0, summary.getCountsByStatus().size());
    }

    /**
     * Verifies that buildSummary includes grouped counts and rating summary.
     */
    @Test
    public void testBuildSummary_includesGroupedStatistics() {
        List<CatalogItem> items = List.of(
                new CatalogItem.Builder()
                        .id("m1")
                        .name("Model One")
                        .assetType(AssetType.MODEL)
                        .category(ItemCategory.NLP)
                        .taskType("TEXT_CLASSIFICATION")
                        .modality("TEXT")
                        .license("OPEN")
                        .difficulty(DifficultyLevel.BEGINNER)
                        .releaseYear(2022)
                        .organization("Org A")
                        .sizeLabel("Base")
                        .description("")
                        .impactNote("")
                        .sourceLink("")
                        .thumbnailPath("")
                        .tags(Set.of("nlp"))
                        .build(),
                new CatalogItem.Builder()
                        .id("m2")
                        .name("Model Two")
                        .assetType(AssetType.DATASET)
                        .category(ItemCategory.COMPUTER_VISION)
                        .taskType("IMAGE_CLASSIFICATION")
                        .modality("IMAGE")
                        .license("OPEN")
                        .difficulty(DifficultyLevel.INTERMEDIATE)
                        .releaseYear(2024)
                        .organization("Org B")
                        .sizeLabel("Large")
                        .description("")
                        .impactNote("")
                        .sourceLink("")
                        .thumbnailPath("")
                        .tags(Set.of("vision"))
                        .build()
        );

        Map<String, UserItemData> userData = new HashMap<>();
        userData.put("m1", new UserItemData("m1", "", ItemStatus.USEFUL, 5, Set.of()));
        userData.put("m2", new UserItemData("m2", "", ItemStatus.IN_PROGRESS, 3, Set.of()));

        StatisticsService service = new StatisticsService();
        StatisticsSummary summary = service.buildSummary(items, userData);

        assertEquals(2, summary.getTotalItemCount());
        assertEquals(2, summary.getRatedItemCount());
        assertEquals(4.0, summary.getAverageRating());

        assertEquals(1, summary.getCountsByAssetType().get("MODEL"));
        assertEquals(1, summary.getCountsByAssetType().get("DATASET"));

        assertEquals(1, summary.getCountsByCategory().get("NLP"));
        assertEquals(1, summary.getCountsByCategory().get("COMPUTER_VISION"));

        assertEquals(1, summary.getCountsByTaskType().get("TEXT_CLASSIFICATION"));
        assertEquals(1, summary.getCountsByTaskType().get("IMAGE_CLASSIFICATION"));

        assertEquals(1, summary.getCountsByStatus().get("USEFUL"));
        assertEquals(1, summary.getCountsByStatus().get("IN_PROGRESS"));
    }
}
