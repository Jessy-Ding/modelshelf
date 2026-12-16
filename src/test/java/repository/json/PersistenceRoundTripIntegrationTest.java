package repository.json;

import model.ItemStatus;
import model.SavedList;
import model.SavedListEntry;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;

/**
 * Tests Persistence Round Trip Integration behavior.
 */
class PersistenceRoundTripIntegrationTest {

    private final JsonListRepository listRepository = new JsonListRepository();
    private final JsonUserDataRepository userDataRepository = new JsonUserDataRepository();

    @TempDir
    Path tempDir;

    /**
     * Verifies that saved lists round trip preserves semantic content.
     */
    @Test
    void savedListsRoundTripPreservesSemanticContent() {
        Path path = tempDir.resolve("lists.json");
        SavedList original = new SavedList("study-list", "Study List", List.of(
                new SavedListEntry("bert", "baseline", 0),
                new SavedListEntry("gpt2", "read paper", 1)
        ));

        listRepository.saveLists(List.of(original), path.toString());
        List<SavedList> loaded = listRepository.loadLists(path.toString());

        assertEquals(1, loaded.size());
        SavedList reloaded = loaded.get(0);
        assertEquals(original.getId(), reloaded.getId());
        assertEquals(original.getName(), reloaded.getName());
        assertEquals(original.getEntries().size(), reloaded.getEntries().size());
        for (int index = 0; index < original.getEntries().size(); index++) {
            SavedListEntry expected = original.getEntries().get(index);
            SavedListEntry actual = reloaded.getEntries().get(index);
            assertEquals(expected.getItemId(), actual.getItemId());
            assertEquals(expected.getMemo(), actual.getMemo());
            assertEquals(expected.getRank(), actual.getRank());
        }
    }

    /**
     * Verifies that user data round trip preserves semantic content.
     */
    @Test
    void userDataRoundTripPreservesSemanticContent() {
        Path path = tempDir.resolve("user-data.json");
        Map<String, UserItemData> original = Map.of(
                "bert", new UserItemData("bert", "strong baseline", ItemStatus.USEFUL, 5, Set.of("nlp", "encoder")),
                "gpt2", new UserItemData("gpt2", "", ItemStatus.IN_PROGRESS, 3, Set.of("generation"))
        );

        userDataRepository.saveUserData(original, path.toString());
        Map<String, UserItemData> loaded = userDataRepository.loadUserData(path.toString());

        assertEquals(original.keySet(), loaded.keySet());
        for (String itemId : original.keySet()) {
            UserItemData expected = original.get(itemId);
            UserItemData actual = loaded.get(itemId);
            assertEquals(expected.getItemId(), actual.getItemId());
            assertEquals(expected.getNotes(), actual.getNotes());
            assertEquals(expected.getStatus(), actual.getStatus());
            assertEquals(expected.getPersonalRating(), actual.getPersonalRating());
            assertIterableEquals(expected.getUserTags().stream().sorted().toList(),
                    actual.getUserTags().stream().sorted().toList());
        }
    }
}
