package repository.json;

import model.SavedList;
import model.SavedListEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.RepositoryException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests Json List Repository behavior.
 */
class JsonListRepositoryTest {

    private final JsonListRepository repository = new JsonListRepository();

    @TempDir
    Path tempDir;

    /**
     * Verifies that missing lists file returns empty collection.
     */
    @Test
    void missingListsFileReturnsEmptyCollection() {
        assertTrue(repository.loadLists(tempDir.resolve("lists.json").toString()).isEmpty());
    }

    @Test
    void malformedListsFileThrowsClearException() throws IOException {
        Path path = tempDir.resolve("lists.json");
        Files.writeString(path, "{");

        assertThrows(RepositoryException.class, () -> repository.loadLists(path.toString()));
    }

    @Test
    void emptyListsFileThrowsClearException() throws IOException {
        Path path = tempDir.resolve("lists.json");
        Files.writeString(path, "");

        assertThrows(RepositoryException.class, () -> repository.loadLists(path.toString()));
    }

    /**
     * Verifies that save and load round trip preserves entries.
     */
    @Test
    void saveAndLoadRoundTripPreservesEntries() {
        Path path = tempDir.resolve("lists.json");
        SavedList savedList = new SavedList("study-list", "Study List", List.of(
                new SavedListEntry("bert", "", 0),
                new SavedListEntry("gpt2", "review later", 1)
        ));

        repository.saveLists(List.of(savedList), path.toString());
        List<SavedList> loaded = repository.loadLists(path.toString());

        assertEquals(1, loaded.size());
        assertEquals("Study List", loaded.get(0).getName());
        assertEquals(2, loaded.get(0).getEntries().size());
    }
}
