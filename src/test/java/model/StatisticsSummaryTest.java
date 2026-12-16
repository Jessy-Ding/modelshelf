package model;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests StatisticsSummary behavior.
 */
public class StatisticsSummaryTest {

    /**
     * Verifies that topCategories returns top results in descending order.
     */
    @Test
    public void testTopCategories_returnsTopResultsInDescendingOrder() {
        Map<String, Integer> countsByAssetType = new LinkedHashMap<>();
        countsByAssetType.put("MODEL", 12);
        countsByAssetType.put("DATASET", 11);

        Map<String, Integer> countsByCategory = new LinkedHashMap<>();
        countsByCategory.put("NLP", 17);
        countsByCategory.put("COMPUTER_VISION", 5);
        countsByCategory.put("AUDIO", 2);

        Map<String, Integer> countsByTaskType = new LinkedHashMap<>();
        countsByTaskType.put("TEXT_GENERATION", 4);
        countsByTaskType.put("IMAGE_CLASSIFICATION", 3);

        Map<String, Integer> countsByStatus = new LinkedHashMap<>();
        countsByStatus.put("USEFUL", 2);
        countsByStatus.put("IN_PROGRESS", 1);

        StatisticsSummary summary = new StatisticsSummary(
                countsByAssetType,
                countsByCategory,
                countsByTaskType,
                countsByStatus,
                0.0,
                9,
                0
        );

        Map<String, Integer> top = summary.topCategories(2);

        assertEquals(2, top.size());
        String[] keys = top.keySet().toArray(new String[0]);
        assertEquals("NLP", keys[0]);
        assertEquals("COMPUTER_VISION", keys[1]);
    }

    /**
     * Verifies that topTaskTypes returns top results in descending order.
     */
    @Test
    public void testTopTaskTypes_returnsTopResultsInDescendingOrder() {
        Map<String, Integer> countsByAssetType = new LinkedHashMap<>();
        countsByAssetType.put("MODEL", 12);
        countsByAssetType.put("DATASET", 11);

        Map<String, Integer> countsByCategory = new LinkedHashMap<>();
        countsByCategory.put("NLP", 17);
        countsByCategory.put("COMPUTER_VISION", 5);

        Map<String, Integer> countsByTaskType = new LinkedHashMap<>();
        countsByTaskType.put("TEXT_GENERATION", 4);
        countsByTaskType.put("IMAGE_CLASSIFICATION", 3);
        countsByTaskType.put("QUESTION_ANSWERING", 1);

        Map<String, Integer> countsByStatus = new LinkedHashMap<>();
        countsByStatus.put("USEFUL", 2);
        countsByStatus.put("IN_PROGRESS", 1);

        StatisticsSummary summary = new StatisticsSummary(
                countsByAssetType,
                countsByCategory,
                countsByTaskType,
                countsByStatus,
                0.0,
                9,
                0
        );

        Map<String, Integer> top = summary.topTaskTypes(2);

        assertEquals(2, top.size());
        String[] keys = top.keySet().toArray(new String[0]);
        assertEquals("TEXT_GENERATION", keys[0]);
        assertEquals("IMAGE_CLASSIFICATION", keys[1]);
    }

    /**
     * Verifies that asset-type counts are preserved in the summary.
     */
    @Test
    public void testGetCountsByAssetType_returnsStoredCounts() {
        Map<String, Integer> countsByAssetType = new LinkedHashMap<>();
        countsByAssetType.put("MODEL", 12);
        countsByAssetType.put("DATASET", 11);
        countsByAssetType.put("TOOL", 4);

        Map<String, Integer> countsByCategory = new LinkedHashMap<>();
        countsByCategory.put("NLP", 17);

        Map<String, Integer> countsByTaskType = new LinkedHashMap<>();
        countsByTaskType.put("TEXT_GENERATION", 4);

        Map<String, Integer> countsByStatus = new LinkedHashMap<>();
        countsByStatus.put("USEFUL", 2);

        StatisticsSummary summary = new StatisticsSummary(
                countsByAssetType,
                countsByCategory,
                countsByTaskType,
                countsByStatus,
                0.0,
                9,
                0
        );

        assertEquals(12, summary.getCountsByAssetType().get("MODEL"));
        assertEquals(11, summary.getCountsByAssetType().get("DATASET"));
        assertEquals(4, summary.getCountsByAssetType().get("TOOL"));
    }
}
