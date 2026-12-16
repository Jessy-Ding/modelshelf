package views;

import model.RecommendationSummary;

/**
 * View contract for the recommendation panel.
 *
 * <p>Implementations render the list of recommended items along with
 * the reasoning behind each recommendation.</p>
 */
public interface RecommendationView {

    /**
     * Displays the given recommendation summary to the user.
     *
     * @param summary the recommendation result containing item IDs and reasons
     */
    void displayRecommendations(RecommendationSummary summary);

}
