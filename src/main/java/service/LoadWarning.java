package service;

import java.util.Objects;

/**
 * Machine-readable non-fatal warning emitted during persistence load flows.
 */
public final class LoadWarning {

    public static final String CODE_MISSING_LIST_REFERENCE = "LOAD_MISSING_LIST_REFERENCE";
    public static final String CODE_MISSING_USER_DATA_REFERENCE = "LOAD_MISSING_USER_DATA_REFERENCE";

    private final String code;
    private final String subjectId;
    private final String message;

    /**
     * Creates a load warning.
     *
     * @param code machine-readable warning code
     * @param subjectId identifier associated with the warning
     * @param message human-readable warning message
     */
    public LoadWarning(String code, String subjectId, String message) {
        this.code = requireNonBlank(code, "code");
        this.subjectId = requireNonBlank(subjectId, "subjectId");
        this.message = requireNonBlank(message, "message");
    }

    /**
     * Creates a warning for a saved list entry that references a missing catalog item.
     *
     * @param listName list containing the missing reference
     * @param itemId missing catalog item ID
     * @return warning instance
     */
    public static LoadWarning missingListReference(String listName, String itemId) {
        return new LoadWarning(
                CODE_MISSING_LIST_REFERENCE,
                itemId,
                "List '%s' references missing catalog item '%s'.".formatted(listName, itemId));
    }

    /**
     * Creates a warning for user data that references a missing catalog item.
     *
     * @param itemId missing catalog item ID
     * @return warning instance
     */
    public static LoadWarning missingUserDataReference(String itemId) {
        return new LoadWarning(
                CODE_MISSING_USER_DATA_REFERENCE,
                itemId,
                "User data references missing catalog item '%s'.".formatted(itemId));
    }

    /**
     * Returns the warning code.
     *
     * @return warning code
     */
    public String getCode() {
        return code;
    }

    /**
     * Returns the warning subject identifier.
     *
     * @return warning subject ID
     */
    public String getSubjectId() {
        return subjectId;
    }

    /**
     * Returns the warning message.
     *
     * @return warning message
     */
    public String getMessage() {
        return message;
    }

    /**
     * Renders the warning for display.
     *
     * @return rendered warning text
     */
    public String render() {
        return message;
    }

    /**
     * Validates that a required warning field is non-null and non-blank.
     *
     * @param value candidate value
     * @param fieldName field name used in validation messages
     * @return trimmed non-blank value
     */
    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    /**
     * Compares warnings by code, subject, and rendered message content.
     *
     * @param other other object to compare
     * @return {@code true} when both warnings represent the same warning payload
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof LoadWarning that)) {
            return false;
        }
        return Objects.equals(code, that.code)
                && Objects.equals(subjectId, that.subjectId)
                && Objects.equals(message, that.message);
    }

    /**
     * Returns a hash code derived from the warning payload fields.
     *
     * @return value-based hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(code, subjectId, message);
    }
}
