package model;

import java.util.Objects;

/**
 * Encapsulates the user's filter selections for catalog browsing.
 * All fields are optional — null means "no filter on this dimension."
 * Year range uses Integer to distinguish "not set" (null) from a real value.
 */
public class FilterCriteria {

    private final ItemCategory category;
    private final String modality;
    private final String license;
    private final DifficultyLevel difficulty;
    private final ItemStatus status;
    private final Integer minYear;
    private final Integer maxYear;

    /**
     * Creates an immutable filter snapshot from a builder.
     *
     * @param builder builder containing the chosen filter values
     */
    private FilterCriteria(Builder builder) {
        this.category = builder.category;
        this.modality = normalizeString(builder.modality);
        this.license = normalizeString(builder.license);
        this.difficulty = builder.difficulty;
        this.status = builder.status;
        this.minYear = builder.minYear;
        this.maxYear = builder.maxYear;
    }

    /** Returns an empty criteria that filters nothing. */
    public static FilterCriteria none() {
        return new Builder().build();
    }

    /**
     * Returns the selected category filter.
     *
     * @return category filter or {@code null}
     */
    public ItemCategory getCategory() {
        return category;
    }

    /**
     * Returns the selected modality filter.
     *
     * @return modality filter or {@code null}
     */
    public String getModality() {
        return modality;
    }

    /**
     * Returns the selected license filter.
     *
     * @return license filter or {@code null}
     */
    public String getLicense() {
        return license;
    }

    /**
     * Returns the selected difficulty filter.
     *
     * @return difficulty filter or {@code null}
     */
    public DifficultyLevel getDifficulty() {
        return difficulty;
    }

    /**
     * Returns the selected status filter.
     *
     * @return status filter or {@code null}
     */
    public ItemStatus getStatus() {
        return status;
    }

    /**
     * Returns the inclusive minimum release year filter.
     *
     * @return minimum year or {@code null}
     */
    public Integer getMinYear() {
        return minYear;
    }

    /**
     * Returns the inclusive maximum release year filter.
     *
     * @return maximum year or {@code null}
     */
    public Integer getMaxYear() {
        return maxYear;
    }

    /** Returns true if no filters are active. */
    public boolean isEmpty() {
        return category == null
                && modality == null
                && license == null
                && difficulty == null
                && status == null
                && minYear == null
                && maxYear == null;
    }

    /**
     * Normalizes optional free-text filter values by trimming and lowercasing them.
     *
     * @param value raw filter value
     * @return normalized filter value or {@code null} when blank
     */
    private static String normalizeString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Compares filter criteria by value.
     *
     * @param o other object
     * @return {@code true} when all filter dimensions match
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FilterCriteria that)) return false;
        return category == that.category
                && Objects.equals(modality, that.modality)
                && Objects.equals(license, that.license)
                && difficulty == that.difficulty
                && status == that.status
                && Objects.equals(minYear, that.minYear)
                && Objects.equals(maxYear, that.maxYear);
    }

    /**
     * Returns the value-based hash code.
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(category, modality, license, difficulty, status, minYear, maxYear);
    }

    /**
     * Returns a debug-friendly summary string.
     *
     * @return string representation of this filter criteria
     */
    @Override
    public String toString() {
        return "FilterCriteria{"
                + "category=" + category
                + ", modality='" + modality + '\''
                + ", license='" + license + '\''
                + ", difficulty=" + difficulty
                + ", status=" + status
                + ", minYear=" + minYear
                + ", maxYear=" + maxYear
                + '}';
    }

    // ---------------------------------------------------------------
    // Builder
    // ---------------------------------------------------------------

    /**
     * Builder for {@link FilterCriteria}.
     */
    public static class Builder {
        private ItemCategory category;
        private String modality;
        private String license;
        private DifficultyLevel difficulty;
        private ItemStatus status;
        private Integer minYear;
        private Integer maxYear;

        /**
         * Sets the category filter.
         *
         * @param category category filter
         * @return this builder
         */
        public Builder category(ItemCategory category) {
            this.category = category;
            return this;
        }

        /**
         * Sets the modality filter.
         *
         * @param modality modality filter
         * @return this builder
         */
        public Builder modality(String modality) {
            this.modality = modality;
            return this;
        }

        /**
         * Sets the license filter.
         *
         * @param license license filter
         * @return this builder
         */
        public Builder license(String license) {
            this.license = license;
            return this;
        }

        /**
         * Sets the difficulty filter.
         *
         * @param difficulty difficulty filter
         * @return this builder
         */
        public Builder difficulty(DifficultyLevel difficulty) {
            this.difficulty = difficulty;
            return this;
        }

        /**
         * Sets the user-status filter.
         *
         * @param status user-status filter
         * @return this builder
         */
        public Builder status(ItemStatus status) {
            this.status = status;
            return this;
        }

        /**
         * Sets the minimum release year filter.
         *
         * @param minYear minimum year
         * @return this builder
         */
        public Builder minYear(Integer minYear) {
            this.minYear = minYear;
            return this;
        }

        /**
         * Sets the maximum release year filter.
         *
         * @param maxYear maximum year
         * @return this builder
         */
        public Builder maxYear(Integer maxYear) {
            this.maxYear = maxYear;
            return this;
        }

        /**
         * Builds the filter criteria.
         *
         * @return validated filter criteria
         */
        public FilterCriteria build() {
            if (minYear != null && maxYear != null && minYear > maxYear) {
                throw new IllegalArgumentException(
                        "minYear (" + minYear + ") cannot be greater than maxYear (" + maxYear + ")");
            }
            return new FilterCriteria(this);
        }
    }
}
