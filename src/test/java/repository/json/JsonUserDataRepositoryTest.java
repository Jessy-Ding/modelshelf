package repository.json;

import model.ItemStatus;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.RepositoryErrors;
import repository.RepositoryException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests Json User Data Repository behavior.
 */
class JsonUserDataRepositoryTest {

    private final JsonUserDataRepository repository = new JsonUserDataRepository();

    @TempDir
    Path tempDir;

    /**
     * Verifies that missing user data file returns empty map.
     */
    @Test
    void missingUserDataFileReturnsEmptyMap() {
        assertTrue(repository.loadUserData(tempDir.resolve("user-data.json").toString()).isEmpty());
    }

    @Test
    void malformedUserDataFileThrowsClearException() throws IOException {
        Path path = tempDir.resolve("user-data.json");
        Files.writeString(path, "{");

        assertThrows(RepositoryException.class, () -> repository.loadUserData(path.toString()));
    }

    @Test
    void emptyUserDataFileThrowsClearException() throws IOException {
        Path path = tempDir.resolve("user-data.json");
        Files.writeString(path, "");

        assertThrows(RepositoryException.class, () -> repository.loadUserData(path.toString()));
    }

    /**
     * Verifies that user data round trip ignores extra fields.
     */
    @Test
    void userDataRoundTripIgnoresExtraFields() {
        Path path = tempDir.resolve("user-data.json");
        repository.saveUserData(Map.of(
                "bert", new UserItemData("bert", "useful", ItemStatus.USEFUL, 5, Set.of("nlp"))
        ), path.toString());

        Map<String, UserItemData> loaded = repository.loadUserData(path.toString());

        assertEquals(1, loaded.size());
        assertEquals(ItemStatus.USEFUL, loaded.get("bert").getStatus());
        assertEquals(Set.of("nlp"), loaded.get("bert").getUserTags());
    }

    @Test
    void missingOptionalFieldsDefaultCleanly() throws IOException {
        Path path = tempDir.resolve("user-data.json");
        Files.writeString(path, """
                {
                  "userData": {
                    "bert": {
                      "status": "USEFUL"
                    }
                  }
                }
                """);

        Map<String, UserItemData> loaded = repository.loadUserData(path.toString());

        assertEquals("", loaded.get("bert").getNotes());
        assertEquals(0, loaded.get("bert").getPersonalRating());
        assertTrue(loaded.get("bert").getUserTags().isEmpty());
    }

    @Test
    void invalidStatusFailsClearly() throws IOException {
        Path path = tempDir.resolve("user-data.json");
        Files.writeString(path, """
                {
                  "userData": {
                    "bert": {
                      "status": "NOT_A_STATUS"
                    }
                  }
                }
                """);

        RepositoryException exception = assertThrows(RepositoryException.class, () -> repository.loadUserData(path.toString()));

        assertTrue(exception.getMessage().contains(RepositoryErrors.CODE_INVALID_VALUE));
        assertTrue(exception.getMessage().contains("status"));
    }
}
