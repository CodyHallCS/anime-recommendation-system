package com.anime.engine;

import com.anime.model.Anime;
import com.anime.model.EvaluationResult;
import com.anime.model.RecommendationResult;
import com.anime.model.UserRating;

import java.util.ArrayList;
import java.util.List;

public class EvaluationEngine {
    private final GenreEngine genreEngine;
    private final HybridEngine hybridEngine;
    private final List<Anime> catalog;

    public EvaluationEngine(GenreEngine genreEngine,
                            HybridEngine hybridEngine, List<Anime> catalog){

        this.genreEngine = genreEngine;
        this.hybridEngine = hybridEngine;
        this.catalog = catalog;
    }
    public EvaluationResult evaluateSingle(List<UserRating> ratings, int hiddenAnimeId) {
        List<UserRating> trainingRatings = new ArrayList<>();

        for (UserRating rating : ratings){
            if (rating.getAnimeId() == hiddenAnimeId){
                continue;
            }
            trainingRatings.add(rating);
        }
        var genreRecommendations = genreEngine.recommendAnime(trainingRatings, catalog.size());
        var hybridRecommendations = hybridEngine.recommendAnime(trainingRatings, catalog.size());

        int genreRank = findRank(genreRecommendations, hiddenAnimeId);
        int hybridRank = findRank(hybridRecommendations, hiddenAnimeId);

        return new EvaluationResult(hiddenAnimeId, genreRank, hybridRank);
    }
    private int findRank(List<RecommendationResult> recommendations,
                         int hiddenAnimeId) {

        for (int i = 0; i < recommendations.size(); i++){
            if (recommendations.get(i).anime().getAnimeId() == hiddenAnimeId){
                return i + 1;
            }
        }
        return -1;
    }
    public List<EvaluationResult> evaluateAll(List<UserRating> ratings) {
        List<EvaluationResult> results = new ArrayList<>();

        for (UserRating rating : ratings) {
            if (rating.getScore() < 8) {
                continue;
            }

            EvaluationResult result = evaluateSingle(ratings, rating.getAnimeId());
            results.add(result);
        }

        return results;
    }
    public double calculateHitRate(List<EvaluationResult> results,
                                   int k, boolean hybrid) {

        if (results.isEmpty()){
            return 0.0;
        }
        int hits = 0;
        for (EvaluationResult result : results){
            int rank = hybrid ? result.hybridRank() : result.genreRank();
            if (rank > 0 && rank <= k){
                hits++;
            }
        }
        return (double) hits/ results.size();
    }
    public double calculateMRR(List<EvaluationResult> results,
                               boolean hybrid) {

        if (results.isEmpty()){
            return 0.0;
        }
        double sum = 0;
        for (EvaluationResult result : results){
            int rank = hybrid ? result.hybridRank() : result.genreRank();
            if (rank > 0){
                sum += 1.0/rank;
            }
        }
        return sum / results.size();
    }
}
