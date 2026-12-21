package com.anime.engine;
import com.anime.model.SimilarityResult;

import com.anime.model.Anime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.anime.model.UserRating;

import java.util.Comparator;

import java.util.ArrayList;

public class SemanticEngine {

    private final Map<Integer, Anime> animeById;
    private final Map<Integer, double[]> animeEmbeddings;

    public SemanticEngine(List<Anime> animeCatalog,
                          Map<Integer, double[]> animeEmbeddings) {

        animeById = new HashMap<>();
        for (Anime anime: animeCatalog){
            animeById.put(anime.getAnimeId(), anime);
        }
        this.animeEmbeddings = animeEmbeddings;

    }
    public double cosineSimilarity(double[] vector1, double[] vector2){
        double dotProduct = 0;
        double v1Squared = 0;
        double v2Squared = 0;

        if(vector1.length != vector2.length){
            throw new IllegalArgumentException("Vectors length is not valid");
        }
        for(int i = 0; i < vector1.length; i++){
            dotProduct += vector1[i] * vector2[i];
            v1Squared += vector1[i] * vector1[i];
            v2Squared += vector2[i] * vector2[i];
        }
        if (v1Squared == 0 || v2Squared == 0){
            return 0.0;
        }
        return dotProduct / ((Math.sqrt(v1Squared)) * Math.sqrt(v2Squared));
    }
    public List<SimilarityResult> findSimilarAnime(int animeId, int topN){
        if (topN < 0){
            throw new IndexOutOfBoundsException("Must be greater than zero");
        }

        double[] targetEmbedding = animeEmbeddings.get(animeId);

        if (targetEmbedding == null){
            throw new IllegalArgumentException("Anime does not exist");
        }
        List<SimilarityResult> similarity = new ArrayList<>();

        for(Map.Entry<Integer, double[]> entry : animeEmbeddings.entrySet()){
            if (animeId != entry.getKey()){
                double calculate = cosineSimilarity(targetEmbedding, entry.getValue());

                Anime candidate = animeById.get(entry.getKey());

                similarity.add(new SimilarityResult(candidate, calculate));
            }
        }
        similarity.sort(Comparator.comparingDouble(SimilarityResult::score).reversed());
        return similarity.subList(0, Math.min(topN, similarity.size()));
    }
    public double calculateSemanticScore(int animeId, List<UserRating> ratings) {
        double[] candidateEmbedding = animeEmbeddings.get(animeId);
        if (candidateEmbedding == null){
            return 0.0;
        }
        double weightedSum = 0;
        double totalWeight = 0;

        for (UserRating rating : ratings){
            double[] ratedEmbedding = animeEmbeddings.get(rating.getAnimeId());
            if (ratedEmbedding == null){
                continue;
            }
            double weight = rating.getScore() - 7;
            double similarity = cosineSimilarity(candidateEmbedding, ratedEmbedding);
            weightedSum += similarity * weight;
            totalWeight += Math.abs(weight);
        }
        if (totalWeight == 0){
            return 0.0;
        }
        return weightedSum / totalWeight;
    }
}
