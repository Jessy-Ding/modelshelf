package views;

import java.util.List;

/**
 * View contract for the catalog browsing panel.
 *
 * <p>Implementations render the main item collection and support
 * clearing the display when the catalog is reloaded or filtered.</p>
 */
public interface CatalogView {

    /**
     * Replaces the currently displayed item list with the given identifiers.
     *
     * @param itemIds the catalog item IDs to display, in presentation order
     */
    void displayItems(List<String> itemIds);

}
