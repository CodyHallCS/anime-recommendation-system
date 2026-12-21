package com.anime.controller;

import com.anime.model.Anime;
import com.anime.model.SimilarityResult;
import com.anime.service.AnimeService;
import com.anime.service.RecommendationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/anime")
public class AnimeController {

    private final AnimeService animeService;
    private final RecommendationService recommendationService;


    public AnimeController(AnimeService animeService,
                           RecommendationService recommendationService) {
        this.animeService = animeService;
        this.recommendationService = recommendationService;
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
    @GetMapping("/{animeId}/similar")
    public ResponseEntity<List<SimilarityResult>> getSimilarAnime(
            @PathVariable int animeId,
            @RequestParam(defaultValue = "10") int topN) {
        if (topN < 1 || topN > 100){
            return ResponseEntity.badRequest().build();
        }
        if (animeService.getAnimeById(animeId) == null){
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(recommendationService.findSimilarAnime(animeId, topN));
    }
}
