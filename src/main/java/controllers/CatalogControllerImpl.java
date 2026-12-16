package controllers;

import model.*;
import service.CatalogService;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Implementation of CatalogController.
 * Coordinates between the CatalogPanel (view) and CatalogService (logic).
 */
public class CatalogControllerImpl implements CatalogController {

    private final CatalogService catalogService;
    private List<CatalogItem> allItems;
    private Map<String, UserItemData> userData;

    // Current browsing state
    private SearchQuery currentQuery;
    private FilterCriteria currentFilter;
    private SortOption currentSort;
    private BiConsumer<List<CatalogItem>, Map<String, UserItemData>> resultsPresenter;
    private BiConsumer<CatalogItem, UserItemData> selectionPresenter;

    /**
     * Creates a catalog controller.
     *
     * @param catalogService catalog service for search/filter/sort logic
     * @param allItems full catalog item set
     * @param userData user data keyed by item ID
     */
    public CatalogControllerImpl(CatalogService catalogService,
                                 List<CatalogItem> allItems,
                                 Map<String, UserItemData> userData) {
        this.catalogService = catalogService;
        this.allItems = List.copyOf(allItems);
        this.userData = userData == null ? Map.of() : Map.copyOf(userData);
        this.currentQuery = new SearchQuery();
        this.currentFilter = FilterCriteria.none();
        this.currentSort = SortOption.NAME_ASC;
        this.resultsPresenter = (items, data) -> { };
        this.selectionPresenter = (ignoredItem, ignoredUserData) -> { };
    }

    /** Initializes the catalog view with the current browsing state. */
    @Override
    public void initializeCatalog() {
        refreshView();
    }

    /**
     * Selects a catalog item and notifies the selection presenter.
     *
     * @param itemId selected item ID
     */
    @Override
    public void selectItem(String itemId) {
        CatalogItem item = allItems.stream()
                .filter(candidate -> Objects.equals(candidate.getId(), itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown catalog item id: " + itemId));
        selectionPresenter.accept(item, userData.get(itemId));
    }

    /**
     * Applies a keyword search and refreshes the view.
     *
     * @param keyword search keyword
     */
    @Override
    public void search(String keyword) {
        this.currentQuery = new SearchQuery(keyword);
        refreshView();
    }

    /** Re-renders the view using the current filter state. */
    @Override
    public void applyFilter() {
        refreshView();
    }

    /** Re-renders the view using the current sort state. */
    @Override
    public void applySort() {
        refreshView();
    }

    /** Recomputes the visible catalog results and pushes them to the presenter. */
    @Override
    public void refreshView() {
        List<CatalogItem> result = catalogService.applyView(
                allItems, currentQuery, currentFilter, currentSort, userData);
        resultsPresenter.accept(result, userData);
    }

    // ---------------------------------------------------------------
    // Helper methods
    // ---------------------------------------------------------------

    /** Allows updating filter from outside (e.g., for testing). */
    public void setFilter(FilterCriteria filter) {
        this.currentFilter = filter;
    }

    /** Allows updating sort from outside (e.g., for testing). */
    public void setSort(SortOption sort) {
        this.currentSort = sort;
    }

    /**
     * Sets the presenter used for the visible item ID list.
     *
     * @param itemListPresenter presenter callback
     */
    public void setItemListPresenter(Consumer<List<String>> itemListPresenter) {
        setResultsPresenter(itemListPresenter == null ? null : (items, data) ->
                itemListPresenter.accept(items.stream().map(CatalogItem::getId).toList()));
    }

    /** Supplies ordered results and the same personal data used to filter and sort them. */
    public void setResultsPresenter(BiConsumer<List<CatalogItem>, Map<String, UserItemData>> presenter) {
        this.resultsPresenter = presenter == null ? (items, data) -> { } : presenter;
    }

    /**
     * Sets the presenter used for item selection details.
     *
     * @param selectionPresenter presenter callback
     */
    public void setSelectionPresenter(BiConsumer<CatalogItem, UserItemData> selectionPresenter) {
        this.selectionPresenter = selectionPresenter == null
                ? (ignoredItem, ignoredUserData) -> { }
                : selectionPresenter;
    }

    /**
     * Replaces the user-data snapshot used when rendering item details.
     *
     * @param userData user data keyed by item ID
     */
    public void setUserData(Map<String, UserItemData> userData) {
        this.userData = userData == null ? Map.of() : Map.copyOf(userData);
        refreshView();
    }

    /**
     * Replaces the catalog snapshot used by browse, selection, and search flows.
     *
     * @param allItems replacement catalog items
     */
    public void setCatalogItems(List<CatalogItem> allItems) {
        this.allItems = allItems == null ? List.of() : List.copyOf(allItems);
        refreshView();
    }

    /** Returns the current filtered/sorted results for testing. */
    public List<CatalogItem> getCurrentResults() {
        return catalogService.applyView(
                allItems, currentQuery, currentFilter, currentSort, userData);
    }
}
