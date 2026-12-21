package com.anime.engine;

import com.anime.model.Anime;
import com.anime.model.RecommendationResult;
import com.anime.model.UserRating;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HybridEngineTest {
    private static final double DELTA = 0.0001;
    private HybridEngine engine;

    @BeforeEach
    void setUp() {
        List<Anime> catalog = List.of(
                new Anime(1, "Anime A", Set.of("Action"), ""),
                new Anime(2, "Anime B", Set.of("Action"), ""),
                new Anime(3, "Anime C", Set.of("Romance"), ""),
                new Anime(4, "Anime D", Set.of("Action"), "")
        );

        // D deliberately has no embedding so we can test the fallback.
        Map<Integer, double[]> embeddings = Map.of(
                1, new double[]{1, 0},
                2, new double[]{0.8, 0.6},
                3, new double[]{0, 1}
        );

        GenreEngine genreEngine = new GenreEngine(catalog);
        SemanticEngine semanticEngine = new SemanticEngine(catalog, embeddings);
        engine = new HybridEngine(genreEngine, semanticEngine, catalog);
    }

    @Test
    void highRatingCombinesBothScoresEqually() {
        List<UserRating> ratings = List.of(new UserRating(1, 10));
        List<RecommendationResult> results = engine.recommendAnime(ratings, 3);

        // B has genre score 7.75 and semantic score 0.8.
        // After normalization, their average is (0.75 + 0.90) / 2.
        assertEquals(0.825, scoreFor(results, 2), DELTA);
    }

    @Test
    void lowRatingPenalizesSimilarAnime() {
        List<UserRating> ratings = List.of(new UserRating(1, 4));
        List<RecommendationResult> results = engine.recommendAnime(ratings, 3);

        // B has genre score 6.25 and semantic score -0.8.
        assertEquals(0.341667, scoreFor(results, 2), DELTA);
    }

    @Test
    void conflictingRatingsCombineBothPreferences() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10),
                new UserRating(3, 5)
        );
        List<RecommendationResult> results = engine.recommendAnime(ratings, 2);

        // C affects B's semantic score, but they share no genres.
        // B's semantic score is 0.24, which normalizes to 0.62.
        assertEquals(0.685, scoreFor(results, 2), DELTA);
    }

    @Test
    void missingCandidateEmbeddingKeepsGenreContribution() {
        List<UserRating> ratings = List.of(new UserRating(1, 10));
        List<RecommendationResult> results = engine.recommendAnime(ratings, 3);

        // D's normalized genre score is 0.75. Missing embedding gives 0.50.
        assertEquals(0.625, scoreFor(results, 4), DELTA);
    }

    @Test
    void ratingWithoutEmbeddingStillAffectsGenrePreference() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10),
                new UserRating(4, 10)
        );
        List<RecommendationResult> results = engine.recommendAnime(ratings, 2);

        // Both ratings raise Action to 8.2. Only A contributes to similarity.
        assertEquals(0.85, scoreFor(results, 2), DELTA);
    }

    @Test
    void emptyHistoryGivesAllAnimeTheSameBaseline() {
        List<RecommendationResult> results = engine.recommendAnime(List.of(), 4);

        assertEquals(4, results.size());
        for (RecommendationResult result : results) {
            // Genre baseline 7 normalizes to 2/3. Semantic 0 normalizes to 1/2.
            assertEquals(0.583333, result.score(), DELTA);
        }
    }

    @Test
    void excludesPreviouslyRatedAnime() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10),
                new UserRating(3, 5)
        );
        List<RecommendationResult> results = engine.recommendAnime(ratings, 4);

        assertEquals(2, results.size());
        for (RecommendationResult result : results) {
            assertNotEquals(1, result.anime().getAnimeId());
            assertNotEquals(3, result.anime().getAnimeId());
        }
    }

    @Test
    void ranksCandidatesByDescendingHybridScore() {
        List<UserRating> ratings = List.of(new UserRating(1, 10));
        List<RecommendationResult> results = engine.recommendAnime(ratings, 3);

        // B (0.825), D (0.625), C (0.583333).
        assertEquals(3, results.size());
        assertEquals(2, results.get(0).anime().getAnimeId());
        assertEquals(4, results.get(1).anime().getAnimeId());
        assertEquals(3, results.get(2).anime().getAnimeId());
    }

    @Test
    void topOneSelectsBestCandidateEvenWhenItAppearsLater() {
        List<UserRating> ratings = List.of(new UserRating(1, 4));
        List<RecommendationResult> results = engine.recommendAnime(ratings, 1);

        // Disliking A puts C ahead of both Action titles.
        assertEquals(1, results.size());
        assertEquals(3, results.get(0).anime().getAnimeId());
    }

    @Test
    void oversizedLimitReturnsAllUnratedAnime() {
        List<UserRating> ratings = List.of(new UserRating(1, 10));
        assertEquals(3, engine.recommendAnime(ratings, 100).size());
    }

    @Test
    void zeroLimitReturnsEmptyList() {
        List<UserRating> ratings = List.of(new UserRating(1, 10));
        assertTrue(engine.recommendAnime(ratings, 0).isEmpty());
    }

    @Test
    void fullyRatedCatalogReturnsEmptyList() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10),
                new UserRating(2, 8),
                new UserRating(3, 5),
                new UserRating(4, 6)
        );
        assertTrue(engine.recommendAnime(ratings, 4).isEmpty());
    }

    // Look up a score by ID so scoring tests do not depend on ranking order.
    private double scoreFor(List<RecommendationResult> results, int animeId) {
        for (RecommendationResult result : results) {
            if (result.anime().getAnimeId() == animeId) {
                return result.score();
            }
        }
        throw new AssertionError("Missing recommendation for anime ID " + animeId);
    }
}

