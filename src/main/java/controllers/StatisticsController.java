package controllers;

import java.util.List;
import java.util.Map;

/** Select the population shared by every statistics tab. */
public interface StatisticsController {
    enum Scope { FULL, CURRENT, RATED, UNRATED }

    /** Only catalog entries that still exist contribute to the dashboard. */
    record ListScope(String id, String name, int available, int missing) { }

    default List<ListScope> listScopes() { return List.of(); }

    /** Null when a built-in scope is selected. */
    default ListScope selectedList() { return null; }

    /** Built-in fallback used when no saved list is selected. */
    default Scope selectedScope() { return Scope.FULL; }

    /** Choose a saved list by stable ID for the next refresh. */
    default void selectList(String id) {
        throw new UnsupportedOperationException("Saved lists are unavailable.");
    }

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
