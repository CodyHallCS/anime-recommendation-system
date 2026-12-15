package com.anime;

import com.anime.data.DataLoader;
import com.anime.model.Anime;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import com.anime.engine.SemanticEngine;
import com.anime.model.SimilarityResult;

public class Main {
    public static void main(String[] args) throws IOException {

        List<Anime> catalog = DataLoader.loadAnimeCatalog();

        System.out.println("Successfully loaded "
                + catalog.size() + " anime!");

        Map<Integer, double[]> embeddings = DataLoader.loadAnimeEmbeddings();

        System.out.println("Loaded " + embeddings.size() + " embeddings");

        double[] vector = embeddings.get(1535);

        System.out.println("Dimensions: " + vector.length);
        System.out.println(Arrays.toString(vector));

        SemanticEngine engine = new SemanticEngine(catalog, embeddings);

        List<SimilarityResult> results = engine.findSimilarAnime(1535, 5);

        System.out.println("\nAnime similar to Death Note:");

        for (SimilarityResult result : results) {
            System.out.printf("%s: %.4f%n",
                    result.anime().getTitle(),
                    result.score());
        }
    }
}