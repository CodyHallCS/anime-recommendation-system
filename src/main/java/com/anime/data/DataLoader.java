package com.anime.data;

import com.anime.model.Anime;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;
import com.anime.model.UserRating;

public class DataLoader {

    public static List<Anime> loadAnimeCatalog() throws IOException {
        ObjectMapper mapper = new ObjectMapper();

        try (InputStream input = DataLoader.class
                .getResourceAsStream("/data/anime_catalog.json")) {

            if (input == null) {
                throw new IOException("Anime catalog not found");
            }

            JsonNode root = mapper.readTree(input);
            List<Anime> catalog = new ArrayList<>();

            for(JsonNode node: root){
                Set<String> genres = new HashSet<>();

                int animeId = node.get("anime_id").asInt();
                String title = node.get("title").asText();
                String synopsis = node.get("synopsis").asText();

                for(JsonNode genreNode: node.get("genres")){
                    genres.add(genreNode.asText());
                }
                Anime anime = new Anime(animeId, title, genres, synopsis);
                catalog.add(anime);

            }

            return catalog;
        }
    }
    public static Map<Integer, double[]> loadAnimeEmbeddings() throws IOException{
        ObjectMapper mapper = new ObjectMapper();

        try(InputStream input = DataLoader.class.
                getResourceAsStream("/data/anime_embeddings.json")){

            if (input == null){
                throw new IOException("File does not exist");
            }
            JsonNode root = mapper.readTree(input);
            Map<Integer, double[]> embeddings = new HashMap<>();

            for (Map.Entry<String, JsonNode> entry : root.properties()){
                int animeId = Integer.parseInt(entry.getKey());
                JsonNode vectorNode = entry.getValue();

                double[] vector = new double[vectorNode.size()];
                for (int i = 0; i < vector.length; i++){
                    vector[i] = vectorNode.get(i).asDouble();
                }
                embeddings.put(animeId, vector);
            }
            return embeddings;
        }

    }
    public static List<UserRating> loadUserRatings() throws IOException {
        ObjectMapper mapper = new ObjectMapper();

        try (InputStream input = DataLoader.class.
                getResourceAsStream("/data/sample_ratings.json")){

            if (input == null){
                throw new IOException("File does not exist");
            }
            JsonNode root = mapper.readTree(input);
            List<UserRating> ratings = new ArrayList<>();

            for (JsonNode node : root) {
                int animeId = node.get("anime_id").asInt();
                int score = node.get("score").asInt();
                ratings.add(new UserRating(animeId, score));
            }
            return ratings;
        }
    }
}