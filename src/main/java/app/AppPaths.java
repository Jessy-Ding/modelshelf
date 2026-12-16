package app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Centralized production-safe app paths.
 */
public final class AppPaths {

    private static final String DATA_DIR_PROPERTY = "modelshelf.data.dir";
    private static final String DEFAULT_PARENT_DIR = "Documents";
    private static final String DEFAULT_DIR_NAME = "ModelShelf";
    private static final String USER_DIR_NAME = "user";
    private static final String IMPORTED_DIR_NAME = "imported";

    /** Prevents instantiation of this static path utility. */
    private AppPaths() {
    }

    /**
     * Returns the default catalog resource location.
     *
     * @return catalog resource path
     */
    public static String catalogLocation() {
        return "classpath:seed/catalog.json";
    }

    /**
     * Returns the persisted user-data file path.
     *
     * @return user-data file path
     */
    public static String userDataPath() {
        return userFile("user-data.json").toString();
    }

    /**
     * Returns the persisted saved-lists file path.
     *
     * @return saved-lists file path
     */
    public static String listsPath() {
        return userFile("lists.json").toString();
    }

    /**
     * Returns the default CSV export target for saved lists.
     *
     * @return CSV export path
     */
    public static String defaultCsvExportPath() {
        return userFile("lists-export.csv").toString();
    }

    /**
     * Returns the directory used for user-owned app data files.
     *
     * @return user data directory
     */
    public static Path userDirectory() {
        return subdirectory(USER_DIR_NAME);
    }

    /**
     * Returns the directory used for imported data snapshots.
     *
     * @return imported data directory
     */
    public static Path importedDirectory() {
        return subdirectory(IMPORTED_DIR_NAME);
    }

    /**
     * Returns the default imported catalog snapshot path.
     *
     * @return imported catalog file path
     */
    public static String importedCatalogPath() {
        return importedFile("imported-catalog.json").toString();
    }

    /**
     * Builds the snapshot path for a provider-specific import.
     *
     * @param providerKey provider identifier to normalize into the file name
     * @return provider snapshot file path
     */
    public static String providerSnapshotPath(String providerKey) {
        String normalizedProvider = providerKey == null ? "" : providerKey.trim().toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9._-]+", "-");
        if (normalizedProvider.isBlank()) {
            throw new IllegalArgumentException("providerKey must not be blank");
        }
        return importedFile("provider-" + normalizedProvider + "-snapshot.json").toString();
    }

    /**
     * Returns the root application data directory, creating it if needed.
     * By default the directory lives under the user's Documents folder so the
     * data is visible and survives source-code updates or re-clones.
     *
     * @return root app data directory
     */
    public static Path dataDirectory() {
        String configured = System.getProperty(DATA_DIR_PROPERTY);
        Path directory = configured == null || configured.isBlank()
                ? Path.of(System.getProperty("user.home"), DEFAULT_PARENT_DIR, DEFAULT_DIR_NAME)
                : Path.of(configured);
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to create app data directory: " + directory, exception);
        }
        return directory;
    }

    /**
     * Resolves a file within the user-owned application data directory.
     *
     * @param fileName file name to resolve
     * @return path under the user data directory
     */
    private static Path userFile(String fileName) {
        return userDirectory().resolve(fileName);
    }

    /**
     * Resolves a file within the imported snapshot directory.
     *
     * @param fileName file name to resolve
     * @return path under the imported data directory
     */
    private static Path importedFile(String fileName) {
        return importedDirectory().resolve(fileName);
    }

    /**
     * Resolves and creates a named application subdirectory.
     *
     * @param directoryName subdirectory name
     * @return ensured subdirectory path
     */
    private static Path subdirectory(String directoryName) {
        Path directory = dataDirectory().resolve(directoryName);
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to create app subdirectory: " + directory, exception);
        }
        return directory;
    }
}
