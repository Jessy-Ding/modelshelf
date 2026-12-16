package model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Aggregate root for a user-curated saved list.
 */
public class SavedList {

    private final String id;
    private String name;
    private final List<SavedListEntry> entries;

    /**
     * Creates a saved list with a generated ID.
     *
     * @param name list name
     */
    public SavedList(String name) {
        this(UUID.randomUUID().toString(), name, List.of());
    }

    /**
     * Creates a saved list with explicit state.
     *
     * @param id list identifier
     * @param name list name
     * @param entries initial entries
     */
    public SavedList(String id, String name, List<SavedListEntry> entries) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        this.id = id.trim();
        rename(name);
        this.entries = new ArrayList<>();
        if (entries != null) {
            for (SavedListEntry entry : entries) {
                addEntry(entry);
            }
        }
    }

    /** @return saved list identifier */
    public String getId() {
        return id;
    }

    /** @return saved list name */
    public String getName() {
        return name;
    }

    /** @return ordered list entries */
    public List<SavedListEntry> getEntries() {
        return List.copyOf(entries);
    }

    /**
     * Adds an entry when its item is not already present.
     *
     * @param entry entry to add
     */
    public void addEntry(SavedListEntry entry) {
        if (entry == null) {
            throw new IllegalArgumentException("entry must not be null");
        }
        if (containsItem(entry.getItemId())) {
            return;
        }
        entries.add(new SavedListEntry(entry.getItemId(), entry.getMemo(), entries.size()));
    }

    /**
     * Removes an entry by item ID.
     *
     * @param itemId item ID to remove
     */
    public void removeEntry(String itemId) {
        entries.removeIf(entry -> entry.getItemId().equals(itemId));
        normalizeRanks();
    }

    /**
     * Returns whether the list already contains the given item.
     *
     * @param itemId item ID to check
     * @return {@code true} when present
     */
    public boolean containsItem(String itemId) {
        return entries.stream().anyMatch(entry -> entry.getItemId().equals(itemId));
    }

    /**
     * Moves an entry to a new index and normalizes ranks.
     *
     * @param itemId item ID to move
     * @param newIndex destination index
     */
    public void moveEntry(String itemId, int newIndex) {
        if (newIndex < 0 || newIndex >= entries.size()) {
            throw new IndexOutOfBoundsException("newIndex out of bounds");
        }
        SavedListEntry entry = entries.stream()
                .filter(candidate -> candidate.getItemId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown list item: " + itemId));
        entries.remove(entry);
        entries.add(newIndex, entry);
        normalizeRanks();
    }

    /**
     * Renames the list.
     *
     * @param name new list name
     */
    public void rename(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.name = name.trim();
    }

    /**
     * Reassigns contiguous ranks after structural modifications so stored order remains stable.
     */
    private void normalizeRanks() {
        for (int index = 0; index < entries.size(); index++) {
            entries.set(index, entries.get(index).withRank(index));
        }
    }
}
