package model;

import java.util.Objects;

/**
 * Entry stored inside a saved list.
 */
public class SavedListEntry {

    private final String itemId;
    private final String memo;
    private final int rank;

    /**
     * Creates a saved-list entry.
     *
     * @param itemId catalog item ID
     * @param memo user memo text
     * @param rank zero-based position in the list
     */
    public SavedListEntry(String itemId, String memo, int rank) {
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("itemId must not be blank");
        }
        if (rank < 0) {
            throw new IllegalArgumentException("rank must be non-negative");
        }
        this.itemId = itemId.trim();
        this.memo = memo == null ? "" : memo.trim();
        this.rank = rank;
    }

    /** @return catalog item ID */
    public String getItemId() {
        return itemId;
    }

    /** @return memo text */
    public String getMemo() {
        return memo;
    }

    /** @return zero-based rank */
    public int getRank() {
        return rank;
    }

    /**
     * Returns a copy with an updated rank.
     *
     * @param updatedRank new rank
     * @return copied entry with the new rank
     */
    public SavedListEntry withRank(int updatedRank) {
        return new SavedListEntry(itemId, memo, updatedRank);
    }

    /**
     * Returns a copy with updated memo text.
     *
     * @param updatedMemo new memo text
     * @return copied entry with the new memo
     */
    public SavedListEntry withMemo(String updatedMemo) {
        return new SavedListEntry(itemId, updatedMemo, rank);
    }

    /**
     * Compares entries by value.
     *
     * @param other other object
     * @return {@code true} when the item ID, memo, and rank match
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SavedListEntry that)) {
            return false;
        }
        return rank == that.rank
                && Objects.equals(itemId, that.itemId)
                && Objects.equals(memo, that.memo);
    }

    /**
     * Returns the value-based hash code.
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(itemId, memo, rank);
    }
}
