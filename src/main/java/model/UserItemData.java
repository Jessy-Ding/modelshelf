package model;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Stores user-specific data for a catalog item: notes, status, rating, and tags.
 */
public class UserItemData {

    private final String itemId;
    private String notes;
    private ItemStatus status;
    private int personalRating;
    private Set<String> userTags;

    /**
     * Creates user-specific data for a catalog item.
     *
     * @param itemId catalog item ID
     * @param notes personal notes
     * @param status personal workflow status
     * @param personalRating personal rating from 0 to 5
     * @param userTags personal tags
     */
    public UserItemData(String itemId, String notes, ItemStatus status,
                        int personalRating, Set<String> userTags) {
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("itemId must not be blank");
        }
        this.itemId = itemId.trim();
        updateNotes(notes);
        updateStatus(status == null ? ItemStatus.TO_EXPLORE : status);
        updateRating(personalRating);
        replaceUserTags(userTags);
    }

    /** @return catalog item ID */
    public String getItemId() { return itemId; }
    /** @return personal notes */
    public String getNotes() { return notes; }
    /** @return workflow status */
    public ItemStatus getStatus() { return status; }
    /** @return personal rating from 0 to 5 */
    public int getPersonalRating() { return personalRating; }
    /** @return normalized user tags */
    public Set<String> getUserTags() { return Set.copyOf(userTags); }

    /**
     * Replaces the personal notes.
     *
     * @param notes updated notes
     */
    public void updateNotes(String notes) {
        this.notes = notes == null ? "" : notes.trim();
    }

    /**
     * Replaces the workflow status.
     *
     * @param status updated status
     */
    public void updateStatus(ItemStatus status) {
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    /**
     * Replaces the personal rating.
     *
     * @param personalRating updated rating from 0 to 5
     */
    public void updateRating(int personalRating) {
        if (personalRating < 0 || personalRating > 5) {
            throw new IllegalArgumentException("personalRating must be between 0 and 5");
        }
        this.personalRating = personalRating;
    }

    /**
     * Replaces the user tags with a normalized copy.
     *
     * @param userTags updated user tags
     */
    public void replaceUserTags(Set<String> userTags) {
        this.userTags = normalizeTags(userTags);
    }

    /**
     * Normalizes raw user tags by trimming values, lowercasing them, and discarding blanks.
     *
     * @param raw raw tag set, possibly {@code null}
     * @return normalized tag set
     */
    private Set<String> normalizeTags(Set<String> raw) {
        Set<String> normalized = new HashSet<>();
        if (raw == null) {
            return normalized;
        }
        for (String tag : raw) {
            if (tag != null && !tag.isBlank()) {
                normalized.add(tag.trim().toLowerCase(java.util.Locale.ROOT));
            }
        }
        return normalized;
    }
}
