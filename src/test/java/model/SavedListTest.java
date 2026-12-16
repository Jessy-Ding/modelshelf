package model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests Saved List behavior.
 */
class SavedListTest {

    /**
     * Verifies that add entry deduplicates by item id.
     */
    @Test
    void addEntryDeduplicatesByItemId() {
        SavedList savedList = new SavedList("Favorites");

        savedList.addEntry(new SavedListEntry("bert", "", 99));
        savedList.addEntry(new SavedListEntry("bert", "duplicate", 0));

        assertEquals(1, savedList.getEntries().size());
        assertEquals(0, savedList.getEntries().get(0).getRank());
    }

    /**
     * Verifies that remove entry normalizes ranks.
     */
    @Test
    void removeEntryNormalizesRanks() {
        SavedList savedList = new SavedList("favorites", "Study List", List.of(
                new SavedListEntry("bert", "", 0),
                new SavedListEntry("gpt2", "", 1),
                new SavedListEntry("vit", "", 2)
        ));

        savedList.removeEntry("gpt2");

        assertEquals(2, savedList.getEntries().size());
        assertEquals(0, savedList.getEntries().get(0).getRank());
        assertEquals(1, savedList.getEntries().get(1).getRank());
    }

    /**
     * Verifies that move entry updates display order.
     */
    @Test
    void moveEntryUpdatesDisplayOrder() {
        SavedList savedList = new SavedList("favorites", "Study List", List.of(
                new SavedListEntry("bert", "", 0),
                new SavedListEntry("gpt2", "", 1),
                new SavedListEntry("vit", "", 2)
        ));

        savedList.moveEntry("vit", 0);

        assertEquals("vit", savedList.getEntries().get(0).getItemId());
        assertEquals("bert", savedList.getEntries().get(1).getItemId());
        assertEquals("gpt2", savedList.getEntries().get(2).getItemId());
    }

    /**
     * Verifies that contains item reflects membership.
     */
    @Test
    void containsItemReflectsMembership() {
        SavedList savedList = new SavedList("Favorites");
        savedList.addEntry(new SavedListEntry("bert", "", 0));

        assertTrue(savedList.containsItem("bert"));
        assertFalse(savedList.containsItem("gpt2"));
    }

    /**
     * Verifies that rename rejects blank names.
     */
    @Test
    void renameRejectsBlankNames() {
        SavedList savedList = new SavedList("Favorites");

        assertThrows(IllegalArgumentException.class, () -> savedList.rename("  "));
    }

    /**
     * Verifies that constructor rejects null entry elements.
     */
    @Test
    void constructorRejectsNullEntryElements() {
        assertThrows(IllegalArgumentException.class,
                () -> new SavedList("favorites", "Study List",
                        java.util.Arrays.asList(new SavedListEntry("bert", "", 0), null)));
    }
}
