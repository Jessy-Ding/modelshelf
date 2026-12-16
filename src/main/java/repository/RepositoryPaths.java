package repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Path;

/**
 * Shared path and resource resolution for repositories.
 */
public final class RepositoryPaths {

    private static final String CLASSPATH_PREFIX = "classpath:";

    /** Prevents instantiation of this static path-resolution utility. */
    private RepositoryPaths() {
    }

    /**
     * Opens an input stream for either a classpath resource or filesystem path.
     *
     * @param location classpath or filesystem location
     * @return opened input stream
     * @throws IOException when the location cannot be opened
     */
    public static InputStream openInputStream(String location) throws IOException {
        if (location != null && location.startsWith(CLASSPATH_PREFIX)) {
            String resourceName = location.substring(CLASSPATH_PREFIX.length());
            InputStream inputStream = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourceName);
            if (inputStream == null) {
                throw new RepositoryException(RepositoryErrors.missingClasspathResource(resourceName));
            }
            return inputStream;
        }
        Path filePath = Path.of(location);
        if (!Files.exists(filePath)) {
            throw new IOException("File not found: " + filePath);
        }
        return Files.newInputStream(filePath);
    }

    /**
     * Opens a buffered reader for either a classpath resource or filesystem path.
     *
     * @param location classpath or filesystem location
     * @return opened buffered reader
     * @throws IOException when the location cannot be opened
     */
    public static BufferedReader openReader(String location) throws IOException {
        if (location != null && location.startsWith(CLASSPATH_PREFIX)) {
            return new BufferedReader(new java.io.InputStreamReader(
                    openInputStream(location), java.nio.charset.StandardCharsets.UTF_8));
        }
        return Files.newBufferedReader(Path.of(location));
    }

    /**
     * Resolves a writable filesystem path and creates parent directories if needed.
     *
     * @param location filesystem location
     * @return writable path
     */
    public static Path writablePath(String location) {
        if (location == null || location.isBlank()) {
            throw new RepositoryException(RepositoryErrors.invalidWriteTarget("<blank>"));
        }
        if (location.startsWith(CLASSPATH_PREFIX)) {
            throw new RepositoryException(RepositoryErrors.invalidWriteTarget(location));
        }
        Path filePath = Path.of(location);
        try {
            Path parent = filePath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException exception) {
            throw new RepositoryException(RepositoryErrors.preparePathFailure(location), exception);
        }
        return filePath;
    }

    /** Never truncate an existing data file if serialization fails. */
    public static void replaceFile(Path output, FileWriter writer) throws IOException {
        Path temp = Files.createTempFile(output.toAbsolutePath().getParent(), ".modelshelf-", ".tmp");
        try {
            writer.write(temp);
            try {
                Files.move(temp, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, output, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @FunctionalInterface
    public interface FileWriter {
        void write(Path temp) throws IOException;
    }
}
