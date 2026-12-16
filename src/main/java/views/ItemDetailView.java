package views;

import model.CatalogItem;
import model.UserItemData;

/**
 * View contract for the item detail panel.
 *
 * <p>Implementations render the full detail of a single catalog item
 * together with any user-owned data (notes, rating, status).</p>
 */
public interface ItemDetailView {

    /**
     * Displays the details of the given catalog item alongside
     * the user's personal data for that item.
     *
     * @param item     the catalog item to display
     * @param userData the user-owned data for this item, or {@code null}
     *                 if no user data exists yet
     */
    void displayItem(CatalogItem item, UserItemData userData);

    /**
     * Clears the detail panel, typically when no item is selected.
     */
    void clearDetails();

    /**
     * Registers a callback invoked when the user requests to edit the item.
     *
     * @param listener the action to run when the edit button is pressed
     */
    void setEditListener(Runnable listener);
}
