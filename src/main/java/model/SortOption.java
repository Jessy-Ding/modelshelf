package model;

/**
 * Supported ordering strategies for catalog browsing.
 * Each constant defines a sort dimension and direction.
 */
public enum SortOption {

    NAME_ASC("Name (A → Z)"),
    YEAR_DESC("Year (Newest First)"),
    CATEGORY_ASC("Category (A → Z)"),
    RATING_DESC("Rating (Highest First)");

    private final String displayLabel;

    SortOption(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    /**
     * Human-readable label for use in combo boxes or menus.
     *
     * @return display label shown to users
     */
    public String getDisplayLabel() {
        return displayLabel;
    }

    /**
     * Returns the display label so UI components can render the enum directly.
     *
     * @return human-readable sort label
     */
    @Override
    public String toString() {
        return displayLabel;
    }
}
