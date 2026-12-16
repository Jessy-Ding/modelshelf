package model;

import java.util.ArrayList;
import java.util.List;

/**
 * Stores the set of item IDs currently selected for side-by-side comparison.
 * Enforces a maximum of 4 items and prevents duplicates.
 */
public class ComparisonSelection {

    private static final int MAX_ITEMS = 4;
    private final List<String> itemIds;

    /**
     * Creates an empty comparison selection.
     */
    public ComparisonSelection() {
        this.itemIds = new ArrayList<>();
    }

    /**
     * Adds an item to the comparison. Ignores duplicates.
     *
     * @param itemId the item ID to add
     * @throws IllegalStateException if the selection is already full
     * @throws IllegalArgumentException if itemId is null or blank
     */
    public void addItem(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("itemId must not be null or blank");
        }
        if (itemIds.contains(itemId)) {
            return;
        }
        if (itemIds.size() >= MAX_ITEMS) {
            throw new IllegalStateException(
                    "Cannot add more than " + MAX_ITEMS + " items to comparison");
        }
        itemIds.add(itemId);
    }

    /**
     * Removes an item from the comparison. No-op if not present.
     */
    public void removeItem(String itemId) {
        itemIds.remove(itemId);
    }

    /**
     * Clears all selected items.
     */
    public void clear() {
        itemIds.clear();
    }

    /**
     * Returns an unmodifiable copy of the selected item IDs.
     */
    public List<String> getItemIds() {
        return List.copyOf(itemIds);
    }

    /**
     * Returns the number of currently selected items.
     */
    public int size() {
        return itemIds.size();
    }

    /**
     * Returns true if the given item is already selected.
     */
    public boolean contains(String itemId) {
        return itemIds.contains(itemId);
    }

    /**
     * Returns true if no items are selected.
     */
    public boolean isEmpty() {
        return itemIds.isEmpty();
    }

    /**
     * Returns true if the selection has reached the maximum.
     */
    public boolean isFull() {
        return itemIds.size() >= MAX_ITEMS;
    }

    /** Returns the maximum number of items allowed in comparison. */
    public static int getMaxItems() {
        return MAX_ITEMS;
    }

    /**
     * Returns a debug-friendly summary string.
     *
     * @return string representation of this selection
     */
    @Override
    public String toString() {
        return "ComparisonSelection{itemIds=" + itemIds + "}";
    }
}
