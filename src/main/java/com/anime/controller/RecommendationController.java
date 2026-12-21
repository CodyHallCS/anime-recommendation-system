package com.anime.controller;

import com.anime.dto.RecommendationRequest;
import com.anime.dto.RatingRequest;
import com.anime.model.RecommendationResult;
import com.anime.model.UserRating;
import com.anime.service.AnimeService;
import com.anime.service.RecommendationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final AnimeService animeService;

    public RecommendationController(RecommendationService recommendationService,
                                    AnimeService animeService) {
        this.recommendationService = recommendationService;
        this.animeService = animeService;
    }
    @PostMapping
    public ResponseEntity<List<RecommendationResult>> getRecommendations(
            @RequestBody RecommendationRequest request,
            @RequestParam(defaultValue = "10") int topN) {
        if (topN < 1 || topN > 100){
            return ResponseEntity.badRequest().build();
        }
        if (request.ratings() == null || request.ratings().isEmpty()){
            return ResponseEntity.badRequest().build();
        }
        List<UserRating> ratings = new ArrayList<>();
        Set<Integer> seenIds = new HashSet<>();

        for (RatingRequest rating : request.ratings()) {
            if (rating == null
                    || rating.animeId() == null
                    || rating.score() == null
                    || rating.score() < 1
                    || rating.score() > 10
                    || animeService.getAnimeById(rating.animeId()) == null
                    || !seenIds.add(rating.animeId())){
                return ResponseEntity.badRequest().build();
            }
            ratings.add(new UserRating(rating.animeId(), rating.score()));
        }
        return ResponseEntity.ok(recommendationService.recommendAnime(ratings, topN));
    }
}
