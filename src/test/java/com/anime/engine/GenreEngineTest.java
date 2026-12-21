package com.anime.engine;

import com.anime.model.Anime;
import com.anime.model.UserRating;
import com.anime.model.RecommendationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class GenreEngineTest {

    private GenreEngine engine;
    private List<Anime> catalog;

    @BeforeEach
    void setUp() {
        catalog = List.of(
                new Anime(1, "Anime A", Set.of("Action"), ""),
                new Anime(2, "Anime B", Set.of("Action", "Fantasy"), ""),
                new Anime(3, "Anime C", Set.of("Romance"), ""),
                new Anime(4, "Anime D", Set.of("Action"), ""),
                new Anime(5, "Anime E", Set.of("Fantasy"), ""),
                new Anime(6, "Anime F", Set.of(), "")
        );

        engine = new GenreEngine(catalog);
    }

    // Testing calculateGenrePreferences()

    @Test
    void emptyRatingsReturnEmptyPreferences() {
        List<UserRating> ratings = List.of();

        Map<String, Double> preferences =
                engine.calculateGenrePreferences(ratings);

        assertTrue(preferences.isEmpty());
    }

    @Test
    void singleHighRatingAppliesSmoothing() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10)
        );

        Map<String, Double> preferences =
                engine.calculateGenrePreferences(ratings);

        assertEquals(7.75, preferences.get("Action"), 0.0001);
    }

    @Test
    void singleLowRatingAppliesSmoothing() {
        List<UserRating> ratings = List.of(
                new UserRating(3, 4)
        );

        Map<String, Double> preferences =
                engine.calculateGenrePreferences(ratings);

        assertEquals(6.25, preferences.get("Romance"), 0.0001);
    }

    @Test
    void neutralRatingReturnsBaseline() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 7)
        );

        Map<String, Double> preferences =
                engine.calculateGenrePreferences(ratings);

        assertEquals(7.0, preferences.get("Action"), 0.0001);
    }

    @Test
    void multipleRatingsIncreaseConfidence() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10),
                new UserRating(4, 10)
        );

        Map<String, Double> preferences =
                engine.calculateGenrePreferences(ratings);

        assertEquals(8.2, preferences.get("Action"), 0.0001);
    }

    @Test
    void multipleGenresApplyFractionalWeighting() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10),
                new UserRating(2, 4)
        );

        Map<String, Double> preferences =
                engine.calculateGenrePreferences(ratings);

        assertEquals(7.4, preferences.get("Action"), 0.0001);
        assertEquals(6.25, preferences.get("Fantasy"), 0.0001);
    }

    // Testing calculateGenreScore()

    @Test
    void knownGenreReturnsPreference() {
        Map<String, Double> preferences = Map.of(
                "Action", 9.0
        );

        double result =
                engine.calculateGenreScore(catalog.get(0), preferences);

        assertEquals(9.0, result, 0.0001);
    }

    @Test
    void unknownGenreReturnsBaseline() {
        Map<String, Double> preferences = Map.of(
                "Action", 9.0
        );

        double result =
                engine.calculateGenreScore(catalog.get(2), preferences);

        assertEquals(7.0, result, 0.0001);
    }

    @Test
    void multipleGenresReturnAverageScore() {
        Map<String, Double> preferences = Map.of(
                "Action", 9.0,
                "Fantasy", 7.0
        );

        double result =
                engine.calculateGenreScore(catalog.get(1), preferences);

        assertEquals(8.0, result, 0.0001);
    }

    @Test
    void animeWithoutGenresReturnsBaseline() {
        Map<String, Double> preferences = Map.of(
                "Action", 9.0
        );

        double result =
                engine.calculateGenreScore(catalog.get(5), preferences);

        assertEquals(7.0, result, 0.0001);
    }

    // Testing recommendAnime()

    @Test
    void recommendationsExcludeRatedAnime() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10),
                new UserRating(3, 5)
        );

        List<RecommendationResult> results =
                engine.recommendAnime(ratings, 10);

        assertEquals(4, results.size());

        for (RecommendationResult result : results) {
            assertNotEquals(1, result.anime().getAnimeId());
            assertNotEquals(3, result.anime().getAnimeId());
        }
    }

    @Test
    void recommendationsAreSortedDescending() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10)
        );

        List<RecommendationResult> results =
                engine.recommendAnime(ratings, 5);

        assertEquals(5, results.size());

        for (int i = 1; i < results.size(); i++) {
            assertTrue(results.get(i - 1).score()
                    >= results.get(i).score());
        }
    }

    @Test
    void highestScoringAnimeAppearsFirst() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10)
        );

        List<RecommendationResult> results =
                engine.recommendAnime(ratings, 5);

        assertEquals(4, results.get(0).anime().getAnimeId());
        assertEquals(7.75, results.get(0).score(), 0.0001);
    }

    @Test
    void recommendationsRespectTopN() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10)
        );

        List<RecommendationResult> results =
                engine.recommendAnime(ratings, 2);

        assertEquals(2, results.size());
    }

    @Test
    void topNExceedingCatalogReturnsAllAvailable() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10)
        );

        List<RecommendationResult> results =
                engine.recommendAnime(ratings, 100);

        assertEquals(5, results.size());
    }

    @Test
    void zeroTopNReturnsEmptyList() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10)
        );

        List<RecommendationResult> results =
                engine.recommendAnime(ratings, 0);

        assertTrue(results.isEmpty());
    }

    @Test
    void emptyRatingsReturnBaselineRecommendations() {
        List<UserRating> ratings = List.of();

        List<RecommendationResult> results =
                engine.recommendAnime(ratings, 6);

        assertEquals(6, results.size());

        for (RecommendationResult result : results) {
            assertEquals(7.0, result.score(), 0.0001);
        }
    }
}
