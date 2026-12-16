package views;

import model.StatisticsSummary;

/**
 * View contract for the statistics dashboard panel.
 *
 * <p>Implementations render collection-level statistics such as
 * category counts, task type distribution, and average ratings.</p>
 */
public interface StatisticsView {

    /**
     * Displays the given statistics summary to the user.
     *
     * @param summary the computed statistics for the catalog and user data
     */
    void displayStatistics(StatisticsSummary summary);

}
