package controllers;

/**
 * Controller interface for recommendation workflow.
 */
public interface RecommendationController {

    /** Recomputes recommendations and sends the result to the presenter. */
    void refreshRecommendations();
}
