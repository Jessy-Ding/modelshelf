package controllers;

import model.CatalogItem;
import model.StatisticsSummary;
import model.UserItemData;
import service.StatisticsService;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Implementation of StatisticsController.
 * Follows the same controller-presenter pattern as other controllers.
 */
public class StatisticsControllerImpl implements StatisticsController {

    private final StatisticsService statisticsService;
    private List<CatalogItem> allItems;
    private Map<String, UserItemData> userData;

    private Supplier<List<CatalogItem>> currentResults;
    private boolean useCurrentResults;
    private Consumer<StatisticsSummary> statisticsPresenter;

    public StatisticsControllerImpl(StatisticsService statisticsService,
                                    List<CatalogItem> allItems,
                                    Map<String, UserItemData> userData) {
        this.statisticsService = statisticsService;
        setCatalogItems(allItems);
        this.userData = userData == null ? Map.of() : Map.copyOf(userData);
        this.statisticsPresenter = ignored -> { };
    }

    /**
     * Rebuilds collection statistics from the current catalog snapshot and user-data snapshot,
     * then forwards the summary to the configured presenter.
     */
    @Override
    public void refreshStatistics() {
        statisticsPresenter.accept(getCurrentStatistics());
    }

    public void setCurrentResultsSupplier(Supplier<List<CatalogItem>> currentResults) {
        this.currentResults = currentResults;
        if (currentResults == null) {
            useCurrentResults = false;
        }
    }

    @Override
    public boolean supportsCurrentResults() {
        return currentResults != null;
    }

    @Override
    public void useCurrentResults(boolean enabled) {
        if (enabled && !supportsCurrentResults()) {
            throw new IllegalStateException("Catalog results are unavailable.");
        }
        useCurrentResults = enabled;
        refreshStatistics();
    }

    /**
     * Replaces the presenter callback that receives refreshed statistics summaries.
     * A {@code null} callback is normalized to a no-op presenter.
     *
     * @param statisticsPresenter presenter callback for statistics results
     */
    public void setStatisticsPresenter(Consumer<StatisticsSummary> statisticsPresenter) {
        this.statisticsPresenter =
                statisticsPresenter == null ? ignored -> { } : statisticsPresenter;
    }

    /**
     * Replaces the user-data snapshot used by subsequent statistics refreshes.
     * A {@code null} map is treated as an empty dataset.
     *
     * @param userData user data keyed by item ID
     */
    public void setUserData(Map<String, UserItemData> userData) {
        this.userData = userData == null ? Map.of() : Map.copyOf(userData);
    }

    /**
     * Replaces the catalog snapshot used by subsequent statistics refreshes.
     *
     * @param allItems replacement catalog items
     */
    public void setCatalogItems(List<CatalogItem> allItems) {
        this.allItems = allItems == null ? List.of() : List.copyOf(allItems);
    }

    /** Resolve live results on every refresh so a previous filter is never cached. */
    public StatisticsSummary getCurrentStatistics() {
        return statisticsService.buildSummary(useCurrentResults ? currentResults.get() : allItems, userData);
    }
}
