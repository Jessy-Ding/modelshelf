package repository;

/**
 * Standardized repository error message factory.
 */
public final class RepositoryErrors {

    public static final String CODE_RESOURCE_MISSING = "REPO_RESOURCE_MISSING";
    public static final String CODE_INVALID_STRUCTURE = "REPO_INVALID_STRUCTURE";
    public static final String CODE_INVALID_VALUE = "REPO_INVALID_VALUE";
    public static final String CODE_LOAD_FAILED = "REPO_LOAD_FAILED";
    public static final String CODE_SAVE_FAILED = "REPO_SAVE_FAILED";
    public static final String CODE_EXPORT_FAILED = "REPO_EXPORT_FAILED";
    public static final String CODE_INVALID_WRITE_TARGET = "REPO_INVALID_WRITE_TARGET";
    public static final String CODE_PATH_PREPARATION_FAILED = "REPO_PATH_PREPARATION_FAILED";

    /** Prevents instantiation of this static error-message factory. */
    private RepositoryErrors() {
    }

    /**
     * Formats a repository error message using the shared message structure.
     *
     * @param code machine-readable error code
     * @param category short error category
     * @param detail detailed error payload
     * @return formatted repository error message
     */
    private static String format(String code, String category, String detail) {
        return "Repository error [" + code + "] " + category + ": " + detail;
    }

    /**
     * Builds an error for a missing classpath resource.
     *
     * @param resourceName missing resource name
     * @return formatted repository error message
     */
    public static String missingClasspathResource(String resourceName) {
        return format(CODE_RESOURCE_MISSING, "resource missing", resourceName);
    }

    /**
     * Builds an error for invalid persisted structure.
     *
     * @param target persistence target
     * @param detail structure detail
     * @return formatted repository error message
     */
    public static String invalidStructure(String target, String detail) {
        return format(CODE_INVALID_STRUCTURE, "invalid structure", target + " - " + detail);
    }

    /**
     * Builds an error for an invalid persisted value.
     *
     * @param target persistence target
     * @param detail value detail
     * @return formatted repository error message
     */
    public static String invalidValue(String target, String detail) {
        return format(CODE_INVALID_VALUE, "invalid value", target + " - " + detail);
    }

    /**
     * Builds a load failure message.
     *
     * @param target persistence target
     * @return formatted repository error message
     */
    public static String loadFailure(String target) {
        return format(CODE_LOAD_FAILED, "load failed", target);
    }

    /**
     * Builds a save failure message.
     *
     * @param target persistence target
     * @return formatted repository error message
     */
    public static String saveFailure(String target) {
        return format(CODE_SAVE_FAILED, "save failed", target);
    }

    /**
     * Builds an export failure message.
     *
     * @param target export target
     * @return formatted repository error message
     */
    public static String exportFailure(String target) {
        return format(CODE_EXPORT_FAILED, "export failed", target);
    }

    /**
     * Builds an invalid write-target message.
     *
     * @param target invalid write location
     * @return formatted repository error message
     */
    public static String invalidWriteTarget(String target) {
        return format(CODE_INVALID_WRITE_TARGET, "invalid write target", target);
    }

    /**
     * Builds a path-preparation failure message.
     *
     * @param target path that could not be prepared
     * @return formatted repository error message
     */
    public static String preparePathFailure(String target) {
        return format(CODE_PATH_PREPARATION_FAILED, "path preparation failed", target);
    }
}
