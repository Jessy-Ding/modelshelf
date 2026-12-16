package controllers;

import model.Catalog;
import model.CatalogItem;
import model.SavedList;
import model.SavedListEntry;
import model.StatisticsSummary;
import model.UserItemData;
import service.StatisticsService;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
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
    private Scope scope = Scope.FULL;
    private Catalog catalog;
    private Supplier<List<SavedList>> savedLists = List::of;
    private List<ListScope> listScopes = List.of();
    private String selectedListId;
    private ListScope selectedList;
    private Map<Scope, Integer> counts = Map.of();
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
        if (currentResults == null && scope == Scope.CURRENT) {
            scope = Scope.FULL;
        }
    }

    /** Read the live workspace, including changes that have not yet been written to disk. */
    public void setSavedListsSupplier(Supplier<List<SavedList>> savedLists) {
        this.savedLists = Objects.requireNonNull(savedLists);
    }

    @Override
    public List<ListScope> listScopes() { return listScopes; }

    @Override
    public ListScope selectedList() { return selectedList; }

    @Override
    public Scope selectedScope() { return scope; }

    @Override
    public void selectList(String id) {
        selectedListId = Objects.requireNonNull(id);
        // If a different list file replaces this one, default to the full catalog.
        scope = Scope.FULL;
    }

    @Override
    public boolean supportsCurrentResults() {
        return currentResults != null;
    }

    @Override
    public void setScope(Scope scope) {
        if (scope == Scope.CURRENT && !supportsCurrentResults()) {
            throw new IllegalStateException("Catalog results are unavailable.");
        }
        selectedListId = null;
        this.scope = scope;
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
        this.catalog = new Catalog(this.allItems);
    }

    /** Resolve live results on every refresh so a previous filter is never cached. */
    public StatisticsSummary getCurrentStatistics() {
        List<CatalogItem> results = currentResults == null ? allItems : currentResults.get();
        int rated = (int) allItems.stream().filter(this::isRated).count();
        counts = Map.of(Scope.FULL, allItems.size(), Scope.CURRENT, results.size(),
                Scope.RATED, rated, Scope.UNRATED, allItems.size() - rated);
        List<CatalogItem> members = refreshLists();
        List<CatalogItem> selected = selectedList != null ? members : switch (scope) {
            case FULL -> allItems;
            case CURRENT -> results;
            case RATED, UNRATED -> allItems.stream()
                    .filter(item -> isRated(item) == (scope == Scope.RATED)).toList();
        };
        return statisticsService.buildSummary(selected, userData);
    }

    /** Build menu counts and the chosen list from the same catalog and membership snapshot. */
    private List<CatalogItem> refreshLists() {
        List<ListScope> options = new ArrayList<>();
        List<CatalogItem> members = new ArrayList<>();
        selectedList = null;
        for (SavedList list : savedLists.get()) {
            boolean selected = list.getId().equals(selectedListId);
            List<SavedListEntry> entries = list.getEntries();
            int missing = 0;
            for (SavedListEntry entry : entries) {
                var item = catalog.findById(entry.getItemId());
                if (item.isEmpty()) {
                    missing++;
                } else if (selected) {
                    members.add(item.get());
                }
            }
            ListScope option = new ListScope(list.getId(), list.getName(), entries.size() - missing, missing);
            options.add(option);
            if (selected) {
                selectedList = option;
            }
        }
        listScopes = List.copyOf(options);
        if (selectedList == null) {
            selectedListId = null;
        }
        return members;
    }

    private boolean isRated(CatalogItem item) {
        UserItemData data = userData.get(item.getId());
        return data != null && data.getPersonalRating() > 0;
    }

    @Override
    public Map<Scope, Integer> scopeCounts() {
        return counts;
    }
}
