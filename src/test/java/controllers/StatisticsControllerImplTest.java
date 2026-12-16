package controllers;

import model.AssetType;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import model.StatisticsSummary;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import service.StatisticsService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Tests Statistics Controller Impl behavior.
 */
public class StatisticsControllerImplTest {

    /**
     * Verifies that refresh statistics calls presenter.
     */
    @Test
    public void testRefreshStatistics_callsPresenter() {
        StatisticsControllerImpl controller = new StatisticsControllerImpl(
                new StatisticsService(),
                createMockItems(3),
                new HashMap<>()
        );

        AtomicReference<StatisticsSummary> captured = new AtomicReference<>();
        controller.setStatisticsPresenter(captured::set);

        controller.refreshStatistics();

        assertNotNull(captured.get());
    }

    /**
     * Verifies that get current statistics not null.
     */
    @Test
    public void testGetCurrentStatistics_notNull() {
        StatisticsControllerImpl controller = new StatisticsControllerImpl(
                new StatisticsService(),
                createMockItems(3),
                new HashMap<>()
        );

        StatisticsSummary summary = controller.getCurrentStatistics();

        assertNotNull(summary);
        assertNotNull(summary.getCountsByCategory());
    }

    /**
     * Verifies that set user data keeps statistics working.
     */
    @Test
    public void testSetUserData_keepsStatisticsWorking() {
        StatisticsControllerImpl controller = new StatisticsControllerImpl(
                new StatisticsService(),
                createMockItems(3),
                new HashMap<>()
        );

        controller.setUserData(new HashMap<>());

        StatisticsSummary summary = controller.getCurrentStatistics();

        assertNotNull(summary);
    }

    /**
     * Creates a list of valid catalog-item fixtures for recommendation-oriented tests.
     * @param n input used by this helper method
     * @return value produced by this helper method
     */
    private List<CatalogItem> createMockItems(int n) {
        List<CatalogItem> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            CatalogItem item = new CatalogItem.Builder()
                    .id("id" + i)
                    .name("name" + i)
                    .assetType(AssetType.MODEL)
                    .category(ItemCategory.NLP)
                    .taskType("TEXT_CLASSIFICATION")
                    .modality("TEXT")
                    .license("OPEN")
                    .difficulty(DifficultyLevel.BEGINNER)
                    .releaseYear(2020)
                    .organization("")
                    .sizeLabel("")
                    .description("")
                    .impactNote("")
                    .sourceLink("")
                    .thumbnailPath("")
                    .tags(new HashSet<>())
                    .build();
            list.add(item);
        }
        return list;
    }
}
