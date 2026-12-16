package model;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Represents the shared metadata for a model, dataset, benchmark, or tool
 * in the catalog. This is read-only reference data — user-specific edits
 * live in UserItemData.
 */
public class CatalogItem {

    private final String id;
    private final String name;
    private final AssetType assetType;
    private final ItemCategory category;
    private final String taskType;
    private final String modality;
    private final String license;
    private final DifficultyLevel difficulty;
    private final int releaseYear;
    private final String organization;
    private final String sizeLabel;
    private final String description;
    private final String impactNote;
    private final String sourceLink;
    private final String thumbnailPath;
    private final Set<String> tags;

    /**
     * Creates an immutable catalog item from a validated builder snapshot.
     *
     * @param builder builder containing candidate field values
     */
    private CatalogItem(Builder builder) {
        this.id = requireNonBlank(builder.id, "id");
        this.name = requireNonBlank(builder.name, "name");
        this.assetType = Objects.requireNonNull(builder.assetType, "assetType must not be null");
        this.category = Objects.requireNonNull(builder.category, "category must not be null");
        this.taskType = requireNonBlank(builder.taskType, "taskType").toUpperCase(java.util.Locale.ROOT);
        this.modality = requireNonBlank(builder.modality, "modality").toUpperCase(java.util.Locale.ROOT);
        this.license = requireNonBlank(builder.license, "license").toUpperCase(java.util.Locale.ROOT);
        this.difficulty = Objects.requireNonNull(builder.difficulty, "difficulty must not be null");
        if (builder.releaseYear <= 0) {
            throw new IllegalArgumentException("releaseYear must be positive");
        }
        this.releaseYear = builder.releaseYear;
        this.organization = builder.organization == null ? "" : builder.organization.trim();
        this.sizeLabel = builder.sizeLabel == null ? "" : builder.sizeLabel.trim();
        this.description = builder.description == null ? "" : builder.description.trim();
        this.impactNote = builder.impactNote == null ? "" : builder.impactNote.trim();
        this.sourceLink = builder.sourceLink == null ? "" : builder.sourceLink.trim();
        this.thumbnailPath = builder.thumbnailPath == null ? "" : builder.thumbnailPath.trim();
        this.tags = normalizeTags(builder.tags);
    }

    /** @return unique catalog item identifier */
    public String getId() { return id; }
    /** @return catalog item display name */
    public String getName() { return name; }
    /** @return catalog asset type */
    public AssetType getAssetType() { return assetType; }
    /** @return catalog category */
    public ItemCategory getCategory() { return category; }
    /** @return canonical task type */
    public String getTaskType() { return taskType; }
    /** @return supported modality */
    public String getModality() { return modality; }
    /** @return license label */
    public String getLicense() { return license; }
    /** @return catalog difficulty level */
    public DifficultyLevel getDifficulty() { return difficulty; }
    /** @return release year */
    public int getReleaseYear() { return releaseYear; }
    /** @return owning or publishing organization */
    public String getOrganization() { return organization; }
    /** @return size label */
    public String getSizeLabel() { return sizeLabel; }
    /** @return human-readable description */
    public String getDescription() { return description; }
    /** @return impact note text */
    public String getImpactNote() { return impactNote; }
    /** @return source link */
    public String getSourceLink() { return sourceLink; }
    /** @return thumbnail resource path */
    public String getThumbnailPath() { return thumbnailPath; }
    /** @return normalized catalog tags */
    public Set<String> getTags() { return Set.copyOf(tags); }

    /**
     * Normalizes raw tag input by trimming values, lowercasing them, and discarding blanks.
     *
     * @param raw raw tag set, possibly {@code null}
     * @return normalized tag set
     */
    private static Set<String> normalizeTags(Set<String> raw) {
        if (raw == null) return new HashSet<>();
        Set<String> normalized = new HashSet<>();
        for (String tag : raw) {
            if (tag != null && !tag.isBlank()) {
                normalized.add(tag.trim().toLowerCase(java.util.Locale.ROOT));
            }
        }
        return normalized;
    }

    /**
     * Validates that a required string field is non-null and non-blank.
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
     * Compares catalog items by ID.
     *
     * @param o other object
     * @return {@code true} when the IDs are equal
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CatalogItem that)) return false;
        return Objects.equals(id, that.id);
    }

    /**
     * Returns the hash code derived from the item ID.
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    /**
     * Returns a debug-friendly summary string.
     *
     * @return string representation of this catalog item
     */
    @Override
    public String toString() {
        return "CatalogItem{id='" + id + "', name='" + name + "'}";
    }

    // ---------------------------------------------------------------
    // Builder
    // ---------------------------------------------------------------

    /**
     * Builder for {@link CatalogItem}.
     */
    public static class Builder {
        private String id;
        private String name;
        private AssetType assetType;
        private ItemCategory category;
        private String taskType;
        private String modality;
        private String license;
        private DifficultyLevel difficulty;
        private int releaseYear;
        private String organization;
        private String sizeLabel;
        private String description;
        private String impactNote;
        private String sourceLink;
        private String thumbnailPath;
        private Set<String> tags;

        /** @param id item ID @return this builder */
        public Builder id(String id) { this.id = id; return this; }
        /** @param name item name @return this builder */
        public Builder name(String name) { this.name = name; return this; }
        /** @param assetType asset type @return this builder */
        public Builder assetType(AssetType assetType) { this.assetType = assetType; return this; }
        /** @param category item category @return this builder */
        public Builder category(ItemCategory category) { this.category = category; return this; }
        /** @param taskType canonical task type @return this builder */
        public Builder taskType(String taskType) { this.taskType = taskType; return this; }
        /** @param modality modality value @return this builder */
        public Builder modality(String modality) { this.modality = modality; return this; }
        /** @param license license value @return this builder */
        public Builder license(String license) { this.license = license; return this; }
        /** @param difficulty difficulty level @return this builder */
        public Builder difficulty(DifficultyLevel difficulty) { this.difficulty = difficulty; return this; }
        /** @param releaseYear release year @return this builder */
        public Builder releaseYear(int releaseYear) { this.releaseYear = releaseYear; return this; }
        /** @param organization publisher or owner @return this builder */
        public Builder organization(String organization) { this.organization = organization; return this; }
        /** @param sizeLabel size label @return this builder */
        public Builder sizeLabel(String sizeLabel) { this.sizeLabel = sizeLabel; return this; }
        /** @param description description text @return this builder */
        public Builder description(String description) { this.description = description; return this; }
        /** @param impactNote impact note text @return this builder */
        public Builder impactNote(String impactNote) { this.impactNote = impactNote; return this; }
        /** @param sourceLink source link @return this builder */
        public Builder sourceLink(String sourceLink) { this.sourceLink = sourceLink; return this; }
        /** @param thumbnailPath thumbnail path @return this builder */
        public Builder thumbnailPath(String thumbnailPath) { this.thumbnailPath = thumbnailPath; return this; }
        /** @param tags tag set @return this builder */
        public Builder tags(Set<String> tags) { this.tags = tags; return this; }

        /**
         * Builds the catalog item.
         *
         * @return validated catalog item
         */
        public CatalogItem build() {
            return new CatalogItem(this);
        }
    }
}
