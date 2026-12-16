package controllers;

/**
 * Controller interface for the side-by-side comparison workflow.
 */
public interface ComparisonController {

    /** Adds an item to the comparison selection. */
    void addItemToComparison(String itemId);

    /** Removes an item from the comparison selection. */
    void removeItemFromComparison(String itemId);

    /** Clears all items from the comparison selection. */
    void clearComparison();

    /** Builds and displays the comparison view. */
    void showComparison();
}
