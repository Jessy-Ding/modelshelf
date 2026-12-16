package model;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests User Item Data behavior.
 */
class UserItemDataTest {

    /**
     * Verifies that constructor normalizes notes and tags.
     */
    @Test
    void constructorNormalizesNotesAndTags() {
        UserItemData data = new UserItemData("bert", "  useful baseline  ", ItemStatus.USEFUL, 4,
                Set.of(" NLP ", "nlp", " Transformer "));

        assertEquals("useful baseline", data.getNotes());
        assertEquals(Set.of("nlp", "transformer"), data.getUserTags());
    }

    /**
     * Verifies that update rating rejects values outside range.
     */
    @Test
    void updateRatingRejectsValuesOutsideRange() {
        UserItemData data = new UserItemData("bert", "", ItemStatus.TO_EXPLORE, 0, Set.of());

        assertThrows(IllegalArgumentException.class, () -> data.updateRating(6));
        assertThrows(IllegalArgumentException.class, () -> data.updateRating(-1));
    }

    /**
     * Verifies that missing status defaults to to explore.
     */
    @Test
    void missingStatusDefaultsToToExplore() {
        UserItemData data = new UserItemData("bert", "", null, 0, Set.of());

        assertEquals(ItemStatus.TO_EXPLORE, data.getStatus());
    }

    /**
     * Verifies that blank item id is rejected.
     */
    @Test
    void blankItemIdIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new UserItemData(" ", "", ItemStatus.TO_EXPLORE, 0, Set.of()));
    }

    /**
     * Verifies that empty tags remain usable.
     */
    @Test
    void emptyTagsRemainUsable() {
        UserItemData data = new UserItemData("bert", "", ItemStatus.TO_EXPLORE, 0, null);

        assertTrue(data.getUserTags().isEmpty());
    }
}
