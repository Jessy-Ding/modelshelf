package views;

import java.util.List;

/**
 * View contract for the saved-list management panel.
 *
 * <p>Implementations render the active list name and its entries,
 * and support clearing the display when no list is active.</p>
 */
public interface ListView {

    /**
     * Replaces the current display with the given list content.
     *
     * @param listName the name of the active saved list
     * @param items    the display-ready entry labels in presentation order
     */
    void displayList(String listName, List<String> items);

}
