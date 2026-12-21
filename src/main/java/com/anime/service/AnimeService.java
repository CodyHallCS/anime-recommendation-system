package com.anime.service;

import com.anime.data.DataLoader;
import com.anime.model.Anime;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;

@Service
public class AnimeService {

    private final List<Anime> animeCatalog;
    private final Map<Integer, Anime> animeById;

    public AnimeService() throws IOException {
        this.animeCatalog = List.copyOf(DataLoader.loadAnimeCatalog());
        this.animeById = new HashMap<>();

        for (Anime anime : animeCatalog){
            animeById.put(anime.getAnimeId(), anime);
        }
    }

    public List<Anime> getAllAnime() {
        return animeCatalog;
    }
    public Anime getAnimeById(int animeId){
        return animeById.get(animeId);
    }
    public List<Anime> searchAnimeByTitle(String title) {
        List<Anime> results = new ArrayList<>();

        String searchTerm = title.strip().toLowerCase(Locale.ROOT);

        for (Anime anime : animeCatalog) {
            if (anime.getTitle().toLowerCase(Locale.ROOT).contains(searchTerm)) {
                results.add(anime);
            }
        }

        return results;
    }

}
