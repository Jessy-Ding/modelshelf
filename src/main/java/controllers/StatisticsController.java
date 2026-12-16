package controllers;

import java.util.Map;

/** Select the population shared by every statistics tab. */
public interface StatisticsController {
    enum Scope { FULL, CURRENT, RATED, UNRATED }

    default boolean supportsCurrentResults() { return false; }

    default void setScope(Scope scope) {
        if (scope != Scope.FULL) {
            throw new UnsupportedOperationException("This scope is unavailable.");
        }
        refreshStatistics();
    }

    default void useCurrentResults(boolean enabled) {
        setScope(enabled ? Scope.CURRENT : Scope.FULL);
    }

    /** Item counts from the same refresh that produced the displayed summary. */
    default Map<Scope, Integer> scopeCounts() { return Map.of(); }

    void refreshStatistics();
}
