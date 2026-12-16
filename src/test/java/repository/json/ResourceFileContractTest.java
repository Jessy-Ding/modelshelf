package repository.json;

import app.AppPaths;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests Resource File Contract behavior.
 */
class ResourceFileContractTest {

    /**
     * Verifies that app data paths are valid file targets.
     */
    @Test
    void appDataPathsAreValidFileTargets() {
        assertTrue(AppPaths.userDataPath().endsWith("user-data.json"));
        assertTrue(AppPaths.listsPath().endsWith("lists.json"));
        assertTrue(Path.of(AppPaths.userDataPath()).getParent().endsWith("user"));
        assertTrue(Path.of(AppPaths.listsPath()).getParent().endsWith("user"));
        assertTrue(Files.exists(Path.of(AppPaths.userDataPath()).getParent()));
        assertTrue(Files.exists(Path.of(AppPaths.listsPath()).getParent()));
        assertTrue(Path.of(AppPaths.importedCatalogPath()).getParent().endsWith("imported"));
        assertTrue(Files.exists(Path.of(AppPaths.importedCatalogPath()).getParent()));
    }
}
