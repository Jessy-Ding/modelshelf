package app;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests App Paths behavior.
 */
class AppPathsTest {

    /**
     * Verifies that catalog uses classpath location.
     */
    @Test
    void catalogUsesClasspathLocation() {
        assertEquals("classpath:seed/catalog.json", AppPaths.catalogLocation());
    }

    /**
     * Verifies that the default data directory is stored under the user's Documents folder.
     */
    @Test
    void dataDirectoryDefaultsToDocumentsModelshelf() {
        String previous = System.getProperty("modelshelf.data.dir");
        try {
            System.clearProperty("modelshelf.data.dir");
            assertEquals(
                    Path.of(System.getProperty("user.home"), "Documents", "ModelShelf"),
                    AppPaths.dataDirectory());
        } finally {
            if (previous == null) {
                System.clearProperty("modelshelf.data.dir");
            } else {
                System.setProperty("modelshelf.data.dir", previous);
            }
        }
    }

    /**
     * Verifies that data directory uses configured property when present.
     */
    @Test
    void dataDirectoryUsesConfiguredPropertyWhenPresent() {
        String previous = System.getProperty("modelshelf.data.dir");
        try {
            System.setProperty("modelshelf.data.dir", Path.of("build", "test-modelshelf-data").toString());
            assertTrue(AppPaths.userDataPath().contains("build"));
            assertTrue(AppPaths.listsPath().contains("lists.json"));
            assertTrue(AppPaths.userDirectory().endsWith("user"));
            assertTrue(AppPaths.importedDirectory().endsWith("imported"));
            assertTrue(AppPaths.importedCatalogPath().endsWith("imported-catalog.json"));
            assertTrue(AppPaths.providerSnapshotPath("huggingface").endsWith("provider-huggingface-snapshot.json"));
        } finally {
            if (previous == null) {
                System.clearProperty("modelshelf.data.dir");
            } else {
                System.setProperty("modelshelf.data.dir", previous);
            }
        }
    }

    /**
     * Verifies that provider snapshot path rejects blank provider keys.
     */
    @Test
    void providerSnapshotPathRejectsBlankProviderKeys() {
        assertThrows(IllegalArgumentException.class, () -> AppPaths.providerSnapshotPath("  "));
    }
}
