package views;

import model.CatalogItem;

import java.util.List;

/**
 * View contract for the side-by-side comparison panel.
 *
 * <p>Implementations render the current comparison selection and the
 * resulting comparison table when the user triggers a comparison.</p>
 */
public interface ComparisonView {

    /**
     * Updates the displayed list of currently selected item IDs.
     *
     * @param itemIds the item IDs currently in the comparison selection
     */
    void updateSelection(List<String> itemIds);

    /**
     * Renders a side-by-side comparison table for the given items.
     *
     * @param items the catalog items to compare
     */
    void displayComparison(List<CatalogItem> items);

    /**
     * Displays an error message to the user.
     *
     * @param message the error message
     */
    void showError(String message);
}
