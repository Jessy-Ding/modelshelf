package model;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Encapsulates the user's search inputs for catalog browsing.
 * Keyword matches against item name, description, or task type.
 * Tags narrow results to items sharing at least one matching tag.
 * All fields are optional — a default SearchQuery matches everything.
 */
public class SearchQuery {

    private final String keyword;
    private final String taskType;
    private final Set<String> tags;

    /**
     * Constructs a SearchQuery with all search parameters.
     *
     * @param keyword  free-text keyword to match against name/description/task, may be null or blank
     * @param taskType canonical task type to match, may be null or blank
     * @param tags     set of tags to match (at least one must overlap), may be null
     */
    public SearchQuery(String keyword, String taskType, Set<String> tags) {
        this.keyword = (keyword == null) ? "" : keyword.trim().toLowerCase(java.util.Locale.ROOT);
        this.taskType = (taskType == null) ? "" : taskType.trim().toLowerCase(java.util.Locale.ROOT);
        this.tags = normalizeTags(tags);
    }

    /** Convenience: empty query that matches everything. */
    public SearchQuery() {
        this("", "", null);
    }

    /** Convenience: keyword-only search. */
    public SearchQuery(String keyword) {
        this(keyword, "", null);
    }

    /**
     * Returns the normalized keyword constraint.
     *
     * @return keyword constraint
     */
    public String getKeyword() {
        return keyword;
    }

    /**
     * Returns the normalized task-type constraint.
     *
     * @return task-type constraint
     */
    public String getTaskType() {
        return taskType;
    }

    /**
     * Returns the normalized tag constraints.
     *
     * @return tag constraint set
     */
    public Set<String> getTags() {
        return Set.copyOf(tags);
    }

    /** Returns true if this query has no constraints and would match everything. */
    public boolean isEmpty() {
        return keyword.isEmpty() && taskType.isEmpty() && tags.isEmpty();
    }

    /**
     * Normalizes raw tag input by trimming values, lowercasing them, and discarding blanks.
     *
     * @param raw raw tag set, possibly {@code null}
     * @return normalized tag set
     */
    private static Set<String> normalizeTags(Set<String> raw) {
        if (raw == null) {
            return new HashSet<>();
        }
        Set<String> normalized = new HashSet<>();
        for (String tag : raw) {
            if (tag != null && !tag.isBlank()) {
                normalized.add(tag.trim().toLowerCase(java.util.Locale.ROOT));
            }
        }
        return normalized;
    }

    /**
     * Compares queries by value.
     *
     * @param o other object
     * @return {@code true} when all constraints match
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SearchQuery that)) return false;
        return Objects.equals(keyword, that.keyword)
                && Objects.equals(taskType, that.taskType)
                && Objects.equals(tags, that.tags);
    }

    /**
     * Returns the value-based hash code.
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(keyword, taskType, tags);
    }

    /**
     * Returns a debug-friendly summary string.
     *
     * @return string representation of this search query
     */
    @Override
    public String toString() {
        return "SearchQuery{"
                + "keyword='" + keyword + '\''
                + ", taskType='" + taskType + '\''
                + ", tags=" + tags
                + '}';
    }
}
