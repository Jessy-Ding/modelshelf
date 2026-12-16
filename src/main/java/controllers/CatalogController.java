package controllers;

import model.FilterCriteria;
import model.SortOption;

/**
 * Controller interface for catalog browsing, search, filter, and sort.
 *
 * <p>Views depend on this interface rather than on the concrete implementation,
 * allowing parallel development and easier testing with mock controllers.</p>
 */
public interface CatalogController {

    /** Called when the app starts to load the initial data. */
    void initializeCatalog();

    /** Called when the user clicks an item in the CatalogPanel's list. */
    void selectItem(String itemId);

    /** Called when the user submits a search query. */
    void search(String keyword);

    /** Sets the current filter criteria for catalog browsing. */
    void setFilter(FilterCriteria filter);

    /** Sets the current sort option for catalog browsing. */
    void setSort(SortOption sort);

    /** Called when the user changes filter selections. */
    void applyFilter();

    /** Called when the user changes the sort option. */
    void applySort();

    /** Called to refresh the view with current search/filter/sort state. */
    void refreshView();
}
