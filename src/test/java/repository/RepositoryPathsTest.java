package repository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.RepositoryErrors;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests Repository Paths behavior.
 */
class RepositoryPathsTest {

    @TempDir
    Path tempDir;

    @Test
    void openInputStreamSupportsClasspathLocations() throws IOException {
        try (InputStream inputStream = RepositoryPaths.openInputStream("classpath:seed/catalog.json")) {
            assertNotNull(inputStream);
            assertTrue(inputStream.read() >= 0);
        }
    }

    @Test
    void openReaderSupportsRegularFilePaths() throws IOException {
        Path file = tempDir.resolve("nested").resolve("lists.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "{\"lists\":[]}");

        try (BufferedReader reader = RepositoryPaths.openReader(file.toString())) {
            assertEquals("{\"lists\":[]}", reader.readLine());
        }
    }

    /**
     * Verifies that writable path creates missing parent directories.
     */
    @Test
    void writablePathCreatesMissingParentDirectories() {
        Path target = tempDir.resolve("deep").resolve("folder").resolve("lists.json");

        Path resolved = RepositoryPaths.writablePath(target.toString());

        assertEquals(target, resolved);
        assertTrue(Files.exists(target.getParent()));
    }

    /**
     * Verifies that writable path rejects classpath writes.
     */
    @Test
    void writablePathRejectsClasspathWrites() {
        assertThrows(RepositoryException.class,
                () -> RepositoryPaths.writablePath("classpath:lists.json"));
    }

    /**
     * Verifies that writable path handles platform style segments.
     */
    @Test
    void writablePathHandlesPlatformStyleSegments() {
        Path target = tempDir.resolve(Path.of("windows-like", "subdir", "user-data.json"));

        Path resolved = RepositoryPaths.writablePath(target.toString());

        assertTrue(resolved.toString().contains("windows-like"));
        assertTrue(Files.exists(resolved.getParent()));
    }

    /**
     * Verifies that missing classpath resource throws clear exception.
     */
    @Test
    void missingClasspathResourceThrowsClearException() {
        RepositoryException exception = assertThrows(RepositoryException.class,
                () -> RepositoryPaths.openInputStream("classpath:missing-resource.json"));
        assertTrue(exception.getMessage().startsWith("Repository error [" + RepositoryErrors.CODE_RESOURCE_MISSING + "]"));
    }

    @Test
    void partialWriteDoesNotTruncateExistingFile() throws IOException {
        Path file = Files.writeString(tempDir.resolve("saved.json"), "original");
        assertThrows(IOException.class, () -> RepositoryPaths.replaceFile(file, temp -> {
            Files.writeString(temp, "partial");
            throw new IOException("simulated storage failure");
        }));
        assertEquals("original", Files.readString(file));
        try (var children = Files.list(tempDir)) {
            assertEquals(1, children.count());
        }
    }
}
