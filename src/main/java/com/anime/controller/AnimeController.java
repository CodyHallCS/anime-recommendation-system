package com.anime.controller;

import com.anime.model.Anime;
import com.anime.service.AnimeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/anime")
public class AnimeController {

    private final AnimeService animeService;

    public AnimeController(AnimeService animeService) {
        this.animeService = animeService;
    }

    @GetMapping
    public List<Anime> getAllAnime() {
        return animeService.getAllAnime();
    }
    @GetMapping("/{animeId}")
    public ResponseEntity<Anime> getAnimeById(@PathVariable int animeId) {

        Anime anime = animeService.getAnimeById(animeId);

        if (anime == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(anime);
    }
    @GetMapping("/search")
    public List<Anime> searchAnimeByTitle(@RequestParam String title) {
        if (title == null || title.isBlank()) {
            return List.of();
        }
        return animeService.searchAnimeByTitle(title);
    }
}
