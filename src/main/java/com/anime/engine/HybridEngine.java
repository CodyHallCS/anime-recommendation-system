package com.anime.engine;

import com.anime.model.Anime;
import com.anime.model.RecommendationResult;
import com.anime.model.UserRating;

import java.util.*;

public class HybridEngine {
    private final GenreEngine genreEngine;
    private final SemanticEngine semanticEngine;
    private final List<Anime> catalog;

    public HybridEngine(GenreEngine genreEngine
            , SemanticEngine semanticEngine, List<Anime> catalog) {

        this.genreEngine = genreEngine;
        this.semanticEngine = semanticEngine;
        this.catalog = catalog;
    }

    public List<RecommendationResult> recommendAnime(
            List<UserRating> ratings, int topN) {

        Map<String, Double> preferences = genreEngine.calculateGenrePreferences(ratings);
        Set<Integer> ratedAnimeIds = new HashSet<>();
        List<RecommendationResult> recommendations = new ArrayList<>();

        for (UserRating rating : ratings) {
            ratedAnimeIds.add(rating.getAnimeId());
        }
        for (Anime anime : catalog) {
            if (ratedAnimeIds.contains(anime.getAnimeId())) {
                continue;
            }
            double genreScore = genreEngine.calculateGenreScore(anime, preferences);

            double semanticScore = semanticEngine.calculateSemanticScore(
                    anime.getAnimeId(), ratings);
            double normalizedGenreScore = (genreScore - 1) / 9.0;
            double normalizedSemanticScore = (semanticScore + 1) / 2.0;

            double hybridScore = (normalizedGenreScore * 0.5)
                    + (normalizedSemanticScore * 0.5);
            recommendations.add(new RecommendationResult(anime, hybridScore));
        }

        recommendations.sort(Comparator.comparingDouble(RecommendationResult::score).reversed());
        return recommendations.subList(0, Math.min(topN, recommendations.size()));
    }
}
