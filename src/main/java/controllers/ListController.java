package controllers;

import model.SavedList;
import java.util.List;

/**
 * Handles saved-list actions requested by the UI.
 */
public interface ListController {
    List<SavedList> getSavedLists();
    SavedList getActiveList();
    void setActiveList(String listId);
    boolean hasUnsavedChanges();
    void moveEntry(String itemId, int position);
    void exportToCsv(String path);

    /**
     * Creates a new saved list.
     *
     * @param listName new list name
     */
    void createNewList(String listName);

    /**
     * Adds the current selected catalog item to the active list.
     */
    void addSelectedItemToList();

    /**
     * Removes an item from the active list.
     *
     * @param itemId item ID to remove
     */
    void removeSelectedItemFromList(String itemId);

    /**
     * Persists the active list state.
     */
    void saveCurrentList();

    /**
     * Loads saved lists from the given file.
     *
     * @param filePath source file path
     */
    void loadList(String filePath);

    /**
     * Exports the active list to CSV format.
     */
    void exportCurrentListToCsv();
}
