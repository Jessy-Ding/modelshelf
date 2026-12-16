package controllers;

import java.util.Set;

/**
 * Handles edit flows for per-item user data.
 */
public interface UserDataController {
    /** Called when the user clicks "Save" inside the EditItemDialog */
    void saveItemData(String itemId, String notes, int rating, String status);

    /** Saves all fields together, including personal tags. */
    void saveItemData(String itemId, String notes, int rating, String status, Set<String> tags);

    /** Called to fetch data before opening the EditItemDialog */
    void loadItemDataForEdit(String itemId);
}
