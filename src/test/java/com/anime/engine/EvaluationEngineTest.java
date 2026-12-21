package com.anime.engine;

import com.anime.model.Anime;
import com.anime.model.EvaluationResult;
import com.anime.model.UserRating;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EvaluationEngineTest {
    private static final double DELTA = 0.0001;
    private EvaluationEngine engine;
    private List<EvaluationResult> ranks;

    @BeforeEach
    void setUp() {
        List<Anime> catalog = List.of(
                new Anime(1, "Anime A", Set.of("Action"), ""),
                new Anime(2, "Anime B", Set.of("Action"), ""),
                new Anime(3, "Anime C", Set.of("Romance"), ""),
                new Anime(4, "Anime D", Set.of("Romance"), "")
        );

        Map<Integer, double[]> embeddings = Map.of(
                1, new double[]{1, 0},
                2, new double[]{0, 1},
                3, new double[]{0, -1},
                4, new double[]{0, 1}
        );

        GenreEngine genre = new GenreEngine(catalog);
        SemanticEngine semantic = new SemanticEngine(catalog, embeddings);
        HybridEngine hybrid = new HybridEngine(genre, semantic, catalog);
        engine = new EvaluationEngine(genre, hybrid, catalog);

        // Hand-picked ranks let us test metric arithmetic independently.
        // Constructor arguments are anime ID, genre rank, hybrid rank.
        ranks = List.of(
                new EvaluationResult(1, 1, 2),
                new EvaluationResult(2, 2, 4),
                new EvaluationResult(3, 4, -1),
                new EvaluationResult(4, -1, 8)
        );
    }

    @Test
    void hidingBProducesDifferentOneBasedRanks() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10),
                new UserRating(2, 8),
                new UserRating(4, 4)
        );

        EvaluationResult result = engine.evaluateSingle(ratings, 2);

        // Only B and C are eligible. B shares A's genre but resembles disliked D.
        assertEquals(1, result.genreRank());
        assertEquals(2, result.hybridRank());
    }

    @Test
    void missingTargetReturnsMinusOneForBothEngines() {
        EvaluationResult result = engine.evaluateSingle(List.of(), 999);

        assertEquals(-1, result.genreRank());
        assertEquals(-1, result.hybridRank());
    }

    @Test
    void evaluationPreservesOriginalRatingsAndOrder() {
        List<UserRating> ratings = new ArrayList<>(List.of(
                new UserRating(1, 10),
                new UserRating(2, 8),
                new UserRating(4, 4)
        ));
        List<UserRating> original = List.copyOf(ratings);

        engine.evaluateSingle(ratings, 2);
        assertEquals(original, ratings);
        engine.evaluateAll(ratings);
        assertEquals(original, ratings);
    }

    @Test
    void scoreOfEightQualifiesAndSevenDoesNot() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 7),
                new UserRating(2, 8)
        );

        List<EvaluationResult> results = engine.evaluateAll(ratings);

        assertEquals(1, results.size());
        assertEquals(2, results.get(0).animeId());
    }

    @Test
    void eachLikedTitleIsHiddenSeparatelyAndLowRatingsStayInTraining() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10),
                new UserRating(2, 8),
                new UserRating(4, 4)
        );

        List<EvaluationResult> results = engine.evaluateAll(ratings);

        assertEquals(2, results.size());
        assertEquals(1, results.get(0).animeId());
        assertEquals(2, results.get(1).animeId());
        // Dropping D's low rating would put B first in the hybrid ranking.
        assertEquals(1, results.get(1).genreRank());
        assertEquals(2, results.get(1).hybridRank());
    }

    @Test
    void noLikedTitlesProduceNoEvaluations() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 7),
                new UserRating(4, 4)
        );
        assertTrue(engine.evaluateAll(ratings).isEmpty());
    }

    @Test
    void emptyHistoryProducesNoEvaluations() {
        assertTrue(engine.evaluateAll(List.of()).isEmpty());
    }

    @Test
    void genreHitRateIncludesRankExactlyAtCutoff() {
        // Genre ranks 1 and 2 both count at K = 2.
        assertEquals(0.5, engine.calculateHitRate(ranks, 2, false), DELTA);
    }

    @Test
    void hybridHitRateUsesHybridRanks() {
        // Only hybrid rank 2 counts at K = 2.
        assertEquals(0.25, engine.calculateHitRate(ranks, 2, true), DELTA);
    }

    @Test
    void largeCutoffStillExcludesMissingResults() {
        assertEquals(0.75, engine.calculateHitRate(ranks, 100, false), DELTA);
    }

    @Test
    void zeroCutoffGivesNoHits() {
        assertEquals(0.0, engine.calculateHitRate(ranks, 0, false), DELTA);
    }

    @Test
    void emptyResultsGiveZeroHitRate() {
        assertEquals(0.0, engine.calculateHitRate(List.of(), 5, true), DELTA);
    }

    @Test
    void genreMrrCountsMissingResultAsZero() {
        // (1 + 1/2 + 1/4 + 0) / 4
        assertEquals(0.4375, engine.calculateMRR(ranks, false), DELTA);
    }

    @Test
    void hybridMrrUsesHybridRanks() {
        // (1/2 + 1/4 + 0 + 1/8) / 4
        assertEquals(0.21875, engine.calculateMRR(ranks, true), DELTA);
    }

    @Test
    void emptyResultsGiveZeroMrr() {
        assertEquals(0.0, engine.calculateMRR(List.of(), false), DELTA);
    }
}

