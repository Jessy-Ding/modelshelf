package controllers;

import model.*;
import service.ComparisonService;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.BiConsumer;

/**
 * Implementation of ComparisonController.
 * Uses presenter callbacks following the same pattern as CatalogControllerImpl.
 *
 * Comparison rules
 * - Comparison selection is separate from the active saved list
 * - At least 2 items required for a useful comparison
 * - Up to 4 items supported
 */
public class ComparisonControllerImpl implements ComparisonController {

    private final ComparisonService comparisonService;
    private final ComparisonSelection selection;
    private Catalog catalog;
    private Map<String, UserItemData> userData;

    // Presenter callbacks
    private Consumer<List<String>> selectionPresenter;
    private BiConsumer<List<CatalogItem>, Map<String, UserItemData>> comparisonPresenter;
    private Consumer<String> errorPresenter;

    /**
     * Creates a comparison controller.
     *
     * @param comparisonService service that resolves comparison items
     * @param catalog catalog used to resolve item IDs
     * @param userData user data keyed by item ID
     */
    public ComparisonControllerImpl(ComparisonService comparisonService,
                                    Catalog catalog,
                                    Map<String, UserItemData> userData) {
        this.comparisonService = comparisonService;
        this.selection = new ComparisonSelection();
        this.catalog = catalog;
        this.userData = userData == null ? Map.of() : Map.copyOf(userData);
        this.selectionPresenter = ignored -> {};
        this.comparisonPresenter = (items, data) -> {};
        this.errorPresenter = ignored -> {};
    }

    /**
     * Adds item to comparison selection. Forwards errors to error presenter.
     *
     * @param itemId item ID to add
     */
    @Override
    public void addItemToComparison(String itemId) {
        if (itemId == null || catalog.findById(itemId).isEmpty()) {
            errorPresenter.accept("This item is no longer in the catalog.");
            return;
        }
        if (selection.contains(itemId)) {
            errorPresenter.accept("This item is already in the comparison.");
            return;
        }
        if (selection.isFull()) {
            errorPresenter.accept("Remove an item before adding another to the comparison.");
            return;
        }
        selection.addItem(itemId);
        refreshSelection();
    }

    /**
     * Removes item from comparison selection and refreshes the view.
     *
     * @param itemId item ID to remove
     */
    @Override
    public void removeItemFromComparison(String itemId) {
        selection.removeItem(itemId);
        refreshSelection();
    }

    /** Clears the current comparison selection. */
    @Override
    public void clearComparison() {
        selection.clear();
        refreshSelection();
    }

    /** Builds comparison data and pushes results to comparison presenter. */
    @Override
    public void showComparison() {
        List<CatalogItem> result;
        try {
            result = comparisonService.buildComparison(selection, catalog, userData);
        } catch (IllegalArgumentException e) {
            errorPresenter.accept(e.getMessage());
            return;
        }
        comparisonPresenter.accept(result, userData);
    }

    // ---------------------------------------------------------------
    // Presenter setters
    // ---------------------------------------------------------------

    /**
     * Sets the presenter used for the raw selection item IDs.
     *
     * @param selectionPresenter presenter callback
     */
    public void setSelectionPresenter(Consumer<List<String>> selectionPresenter) {
        this.selectionPresenter = selectionPresenter == null ? ignored -> {} : selectionPresenter;
    }

    /**
     * Sets the presenter used for resolved comparison items.
     *
     * @param comparisonPresenter presenter callback
     */
    public void setComparisonPresenter(Consumer<List<CatalogItem>> comparisonPresenter) {
        setComparisonDetailsPresenter(comparisonPresenter == null ? null :
                (items, data) -> comparisonPresenter.accept(items));
    }

    /** Supplies both catalog metadata and personal fields from the latest snapshot. */
    public void setComparisonDetailsPresenter(
            BiConsumer<List<CatalogItem>, Map<String, UserItemData>> presenter) {
        this.comparisonPresenter = presenter == null ? (items, data) -> {} : presenter;
    }

    /**
     * Sets the presenter used for recoverable comparison errors.
     *
     * @param errorPresenter presenter callback
     */
    public void setErrorPresenter(Consumer<String> errorPresenter) {
        this.errorPresenter = errorPresenter == null ? ignored -> {} : errorPresenter;
    }

    /**
     * Replaces the user-data snapshot used during comparison.
     *
     * @param userData user data keyed by item ID
     */
    public void setUserData(Map<String, UserItemData> userData) {
        this.userData = userData == null ? Map.of() : Map.copyOf(userData);
        if (selection.size() >= 2) {
            showComparison();
        }
    }

    /**
     * Replaces the catalog snapshot used to resolve comparison item IDs.
     *
     * @param catalog replacement catalog
     */
    public void setCatalog(Catalog catalog) {
        this.catalog = catalog;
        for (String id : selection.getItemIds()) {
            if (catalog.findById(id).isEmpty()) {
                selection.removeItem(id);
            }
        }
        refreshSelection();
    }

    // ---------------------------------------------------------------
    // Getters for testing
    // ---------------------------------------------------------------

    /**
     * Returns the mutable comparison selection used by this controller.
     *
     * @return comparison selection
     */
    public ComparisonSelection getSelection() {
        return selection;
    }

    // ---------------------------------------------------------------
    // Internal
    // ---------------------------------------------------------------

    /**
     * Pushes the current comparison selection item IDs to the configured presenter.
     */
    private void refreshSelection() {
        selectionPresenter.accept(selection.getItemIds());
        if (selection.size() >= 2) {
            showComparison();
        }
    }
}
