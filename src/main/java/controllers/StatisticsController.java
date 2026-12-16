package controllers;

/**
 * Controller interface for statistics workflow.
 */
public interface StatisticsController {

    /** Enables the scope selector only when the catalog can supply live browse results. */
    default boolean supportsCurrentResults() { return false; }

    /** Switches the scope and publishes a fresh summary. */
    default void useCurrentResults(boolean enabled) {
        if (enabled) {
            throw new UnsupportedOperationException("Catalog results are unavailable.");
        }
        refreshStatistics();
    }

    /** Recomputes statistics and sends the result to the presenter. */
    void refreshStatistics();
}
