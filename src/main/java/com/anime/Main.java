package com.anime;

import com.anime.data.DataLoader;
import com.anime.engine.GenreEngine;
import com.anime.engine.HybridEngine;
import com.anime.engine.SemanticEngine;
import com.anime.model.Anime;
import com.anime.model.RecommendationResult;
import com.anime.model.UserRating;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws IOException {

        List<Anime> catalog = DataLoader.loadAnimeCatalog();

        System.out.println("Successfully loaded "
                + catalog.size() + " anime!");

        Map<Integer, double[]> embeddings = DataLoader.loadAnimeEmbeddings();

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
    }
}