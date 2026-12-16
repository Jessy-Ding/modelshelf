package views;

/**
 * View contract for the main application window.
 *
 * <p>Provides display lifecycle control and navigation between the
 * catalog, item detail, and saved list screens.</p>
 */
public interface MainView {

    /**
     * Makes the main window visible to the user.
     */
    void display();

    /**
     * Switches the visible content to the catalog browsing panel.
     */
    void showCatalogView();

    /**
     * Switches the visible content to the item detail panel.
     */
    void showItemDetailView();

    /**
     * Switches the visible content to the saved list panel.
     */
    void showListView();

    /**
     * Switches the visible content to the comparison panel.
     */
    void showComparisonView();

    /**
     * Switches the visible content to the recommendation panel.
     */
    void showRecommendationView();

    /**
     * Switches the visible content to the statistics dashboard panel.
     */
    void showStatisticsView();

    /**
     * Updates the visible storage-location hint shown by the main window.
     *
     * @param storageLocation user-facing storage location text
     */
    void setStorageLocation(String storageLocation);
}
