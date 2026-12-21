package com.anime.engine;

import com.anime.model.Anime;
import com.anime.model.RecommendationResult;
import com.anime.model.UserRating;

import java.util.*;

public class GenreEngine {

    private final Map<Integer, Anime> animeById;
    private static final double BASELINE = 7.0;
    private static final double SMOOTHING = 3.0;

    public GenreEngine(List<Anime> animeList) {
        this.animeById = new HashMap<>();

        for (Anime anime : animeList) {
            animeById.put(anime.getAnimeId(), anime);
        }
    }

    public Map<String, Double> calculateGenrePreferences(
            List<UserRating> ratings) {

        Map<String, Double> genreTotals = new HashMap<>();
        Map<String, Integer> genreCounts = new HashMap<>();
        Map<String, Double> genrePreferences = new HashMap<>();
        Map<String, Double> genreWeights = new HashMap<>();

        for (UserRating rating : ratings) {
            Anime anime = animeById.get(rating.getAnimeId());
            double weight = 1.0 / anime.getGenres().size();

            for (String genre : anime.getGenres()) {
                genreTotals.put(genre, (genreTotals.getOrDefault(genre, 0.0)
                        + (rating.getScore() * weight)));

                genreCounts.put(genre, genreCounts.getOrDefault(genre, 0) + 1);

                genreWeights.put(genre, genreWeights.getOrDefault(genre, 0.0) + weight);
            }
        }

        for (String genre : genreTotals.keySet()) {
            double preference = genreTotals.get(genre) / genreWeights.get(genre);
            int count = genreCounts.get(genre);

            double confidence = count / (count + SMOOTHING);

            double adjustedPreference = BASELINE + confidence * (preference - BASELINE);

            genrePreferences.put(genre, adjustedPreference);
        }

        return genrePreferences;
    }
    public double calculateGenreScore(
            Anime anime, Map<String, Double> preferences) {
        double totalScores = 0;

        for (String genre : anime.getGenres()) {
            totalScores += preferences.getOrDefault(genre, BASELINE);
        }

        double predictedScore = !anime.getGenres().isEmpty()
                ? totalScores / anime.getGenres().size()
                : BASELINE;

        return predictedScore;
    }

    public List<RecommendationResult> recommendAnime(
            List<UserRating> ratings, int topN) {

        Map<String, Double> preferences = calculateGenrePreferences(ratings);

        Set<Integer> ratedAnimeIds = new HashSet<>();

        List<RecommendationResult> recommendations = new ArrayList<>();

        for (UserRating rating : ratings) {
            ratedAnimeIds.add(rating.getAnimeId());
        }

        for (Anime anime : animeById.values()) {
            if (ratedAnimeIds.contains(anime.getAnimeId())) {
                continue;
            }
            double predictedScore = calculateGenreScore(anime, preferences);
            recommendations.add(new RecommendationResult(anime, predictedScore));
        }
        recommendations.sort(Comparator.comparingDouble(RecommendationResult::score)
                .reversed());
        return recommendations.subList(0, Math.min(topN, recommendations.size()));
    }
}