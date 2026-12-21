package com.anime.engine;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import com.anime.model.Anime;
import com.anime.model.SimilarityResult;
import org.junit.jupiter.api.BeforeEach;
import java.util.Set;
import com.anime.model.UserRating;

import static org.junit.jupiter.api.Assertions.*;

public class SemanticEngineTest {

    private SemanticEngine engine;

    @BeforeEach
    void setUp() {
        List<Anime> catalog = List.of(
                new Anime(1, "Anime A", Set.of("Action"), ""),
                new Anime(2, "Anime B", Set.of("Action"), ""),
                new Anime(3, "Anime C", Set.of("Romance"), "")
        );

        Map<Integer, double[]> embeddings = Map.of(
                1, new double[]{1, 0},
                2, new double[]{0.8, 0.6},
                3, new double[]{0, 1}
        );

        engine = new SemanticEngine(catalog, embeddings);
    }

    @Test
    void identicalVectorsReturnOne() {
        double[] vector1 = {1, 2, 3};
        double[] vector2 = {1, 2, 3};

        double result = engine.cosineSimilarity(vector1, vector2);

        assertEquals(1.0, result, 0.0001);
    }
    @Test
    void perpendicularVectorsReturningZero(){
        double[] vector1 = {1, 0};
        double[] vector2 = {0, 1};

        double result = engine.cosineSimilarity(vector1, vector2);

        assertEquals(0.0, result, 0.0001);
    }
    @Test
    void oppositeVectorsReturnNegativeOne(){
        double[] vector1 = {1, 2, 3};
        double[] vector2 = {-1, -2, -3};

        double result = engine.cosineSimilarity(vector1, vector2);

        assertEquals(-1.0, result, 0.0001);
    }
    @Test
    void zeroVectorReturnsZero(){
        double[] vector1 = {0, 0, 0};
        double[] vector2 = {1, 2, 3};

        double result = engine.cosineSimilarity(vector1, vector2);

        assertEquals(0.0, result, 0.0001);
    }
    @Test
    void differentVectorLengthsThrowException(){
        double[] vector1 = {1, 2, 3};
        double[] vector2 = {1, 2};

        assertThrows(IllegalArgumentException.class,
                () -> engine.cosineSimilarity(vector1, vector2));
    }
    @Test
    void findSimilarAnimeReturnsCorrectRanking(){
        List<SimilarityResult> results =
                engine.findSimilarAnime(1, 2);

        assertEquals(2, results.size());
        assertEquals(2, results.get(0).anime().getAnimeId());
        assertEquals(3, results.get(1).anime().getAnimeId());
        assertEquals(0.8, results.get(0).score(), 0.0001);
        assertEquals(0.0, results.get(1).score(), 0.0001);
    }
    @Test
    void findSimilarAnimeRespectsTopN() {
        List<SimilarityResult> results =
                engine.findSimilarAnime(1, 1);

        assertEquals(1, results.size());
        assertEquals(2, results.get(0).anime().getAnimeId());
    }

    @Test
    void topNExceedingCatalogReturnsAllAvailable() {
        List<SimilarityResult> results =
                engine.findSimilarAnime(1, 10);

        assertEquals(2, results.size());
    }

    @Test
    void zeroTopNReturnsEmptyList() {
        List<SimilarityResult> results =
                engine.findSimilarAnime(1, 0);

        assertTrue(results.isEmpty());
    }
    @Test
    void negativeTopNThrowsException() {
        assertThrows(IndexOutOfBoundsException.class,
                () -> engine.findSimilarAnime(1, -1));
    }

    @Test
    void nonexistentAnimeThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> engine.findSimilarAnime(999, 5));
    }
    @Test
    void highlyRatedSimilarAnimeReturnsPositiveScore() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10)
        );

        double result = engine.calculateSemanticScore(2, ratings);

        assertEquals(0.8, result, 0.0001);
    }
    @Test
    void poorlyRatedSimilarAnimeReturnsNegativeScore() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 4)
        );

        double result = engine.calculateSemanticScore(2, ratings);

        assertEquals(-0.8, result, 0.0001);
    }
    @Test
    void neutralRatingReturnsZero() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 7)
        );

        double result = engine.calculateSemanticScore(2, ratings);

        assertEquals(0.0, result, 0.0001);
    }

    @Test
    void emptyRatingsReturnsZero() {
        List<UserRating> ratings = List.of();

        double result = engine.calculateSemanticScore(2, ratings);

        assertEquals(0.0, result, 0.0001);

    }

    @Test
    void missingCandidateEmbeddingReturnsZero() {
        List<UserRating> ratings = List.of(
            new UserRating(1, 10)
        );

        double result = engine.calculateSemanticScore(999, ratings);

        assertEquals(0.0, result, 0.0001);
    }
    @Test
    void multipleRatingsReturnCorrectWeightedScore() {
        List<UserRating> ratings = List.of(
                new UserRating(1, 10),
                new UserRating(3, 5)
        );

        double result = engine.calculateSemanticScore(2, ratings);

        assertEquals(0.24, result, 0.0001);
    }
}
