package model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests Saved List Entry behavior.
 */
class SavedListEntryTest {

    /**
     * Verifies that blank item id is rejected.
     */
    @Test
    void blankItemIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SavedListEntry(" ", "", 0));
    }

    /**
     * Verifies that negative rank is rejected.
     */
    @Test
    void negativeRankIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SavedListEntry("bert", "", -1));
    }

    /**
     * Verifies that with memo preserves rank and id.
     */
    @Test
    void withMemoPreservesRankAndId() {
        SavedListEntry entry = new SavedListEntry("bert", "", 2);

        SavedListEntry updated = entry.withMemo("memo");

        assertEquals("bert", updated.getItemId());
        assertEquals(2, updated.getRank());
        assertEquals("memo", updated.getMemo());
    }
}
