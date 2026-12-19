package com.anime;

import com.anime.data.DataLoader;
import com.anime.engine.EvaluationEngine;
import com.anime.engine.GenreEngine;
import com.anime.engine.HybridEngine;
import com.anime.engine.SemanticEngine;
import com.anime.model.Anime;
import com.anime.model.EvaluationResult;
import com.anime.model.RecommendationResult;
import com.anime.model.UserRating;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws IOException {

        long start = System.nanoTime();
        List<Anime> catalog = DataLoader.loadAnimeCatalog();
        long catalogTime = System.nanoTime() - start;

        System.out.println("Successfully loaded "
                + catalog.size() + " anime!");

        start = System.nanoTime();
        Map<Integer, double[]> embeddings = DataLoader.loadAnimeEmbeddings();
        long embeddingTime = System.nanoTime() - start;

        System.out.println("Loaded " + embeddings.size() + " embeddings");

        List<UserRating> ratings = List.of(
                new UserRating(16498, 10),  // Attack on Titan
                new UserRating(1535, 9),    // Death Note
                new UserRating(20, 8),      // Naruto
                new UserRating(20665, 5),   // Your Lie in April
                new UserRating(101922, 9),  // Demon Slayer
                new UserRating(2167, 6)     // Clannad
        );

        GenreEngine genreEngine = new GenreEngine(catalog);
        SemanticEngine semanticEngine = new SemanticEngine(catalog, embeddings);
        HybridEngine hybridEngine = new HybridEngine(
                genreEngine, semanticEngine, catalog);

        Map<String, Double> preferences =
                genreEngine.calculateGenrePreferences(ratings);

        for (String genre : preferences.keySet()) {
            System.out.printf("%s: %.2f%n", genre, preferences.get(genre));
        }
        List<RecommendationResult> recommendations =
                genreEngine.recommendAnime(ratings, 10);

        System.out.println("\nTop 10 Recommendations:");

        for (RecommendationResult result : recommendations) {
            System.out.printf("%s - %.2f%n",
                    result.anime().getTitle(),
                    result.score());
        }
        System.out.println("\nTop 10 Hybrid Recommendations:");

        List<RecommendationResult> hybridRecommendations =
                hybridEngine.recommendAnime(ratings, 10);

        for (RecommendationResult result : hybridRecommendations) {
            System.out.printf("%-50s %.4f%n",
                    result.anime().getTitle(),
                    result.score());
        }
        EvaluationEngine evaluationEngine = new EvaluationEngine(
                genreEngine, hybridEngine, catalog);

        List<EvaluationResult> results = evaluationEngine.evaluateAll(ratings);

        for (EvaluationResult result : results) {
            System.out.println("Hidden Anime ID: " + result.animeId());
            System.out.println("Genre Rank: " + result.genreRank());
            System.out.println("Hybrid Rank: " + result.hybridRank());
        }
        System.out.println("\n--- Evaluation Metrics ---");

        System.out.printf("Genre Hit Rate@5: %.2f%%%n",
                evaluationEngine.calculateHitRate(results, 5, false) * 100);

        System.out.printf("Hybrid Hit Rate@5: %.2f%%%n",
                evaluationEngine.calculateHitRate(results, 5, true) * 100);

        System.out.printf("Genre Hit Rate@10: %.2f%%%n",
                evaluationEngine.calculateHitRate(results, 10, false) * 100);

        System.out.printf("Hybrid Hit Rate@10: %.2f%%%n",
                evaluationEngine.calculateHitRate(results, 10, true) * 100);

        System.out.printf("Genre MRR: %.4f%n",
                evaluationEngine.calculateMRR(results, false));

        System.out.printf("Hybrid MRR: %.4f%n",
                evaluationEngine.calculateMRR(results, true));

        System.out.println("\n--- First loads in this JVM (ms) ---");
        System.out.printf("Catalog: %.3f%n", catalogTime / 1_000_000.0);
        System.out.printf("Embeddings: %.3f%n", embeddingTime / 1_000_000.0);

        System.out.println("\n--- Warm benchmark (ms): 5 warm-ups, 21 measured runs each ---");
        System.out.printf("%-28s %10s %10s%n", "Operation", "Median", "Mean");
        measure("Catalog reload", DataLoader::loadAnimeCatalog);
        measure("Embedding reload", DataLoader::loadAnimeEmbeddings);
        measure("Genre top 10", () -> genreEngine.recommendAnime(ratings, 10));
        measure("Hybrid top 10", () -> hybridEngine.recommendAnime(ratings, 10));
        measure("Full evaluation", () -> fullEvaluation(evaluationEngine, ratings));
    }

    // Keep a reference to each result so the JVM sees the work as observable.
    private static volatile Object lastResult;

    @FunctionalInterface
    private interface Operation {
        Object run() throws IOException;
    }

    private static void measure(String name, Operation operation) throws IOException {
        // Warm up this operation before collecting samples.
        for (int i = 0; i < 5; i++) {
            lastResult = operation.run();
        }

        long[] samples = new long[21];
        for (int i = 0; i < samples.length; i++) {
            long start = System.nanoTime();
            Object result = operation.run();
            samples[i] = System.nanoTime() - start;
            lastResult = result;
        }
        lastResult = null;

        // With 21 sorted values, index 10 is the median.
        java.util.Arrays.sort(samples);
        double medianMs = samples[samples.length / 2] / 1_000_000.0;
        double meanMs = java.util.Arrays.stream(samples).average().orElseThrow()
                / 1_000_000.0;
        System.out.printf("%-28s %10.3f %10.3f%n", name, medianMs, meanMs);
    }

    private static double[] fullEvaluation(EvaluationEngine engine,
                                           List<UserRating> ratings) {
        List<EvaluationResult> results = engine.evaluateAll(ratings);
        return new double[] {
                engine.calculateHitRate(results, 5, false),
                engine.calculateHitRate(results, 5, true),
                engine.calculateHitRate(results, 10, false),
                engine.calculateHitRate(results, 10, true),
                engine.calculateMRR(results, false),
                engine.calculateMRR(results, true)
        };
    }
}
