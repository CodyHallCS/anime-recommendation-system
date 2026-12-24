package com.anime.controller;

import com.anime.dto.RatingResponse;
import com.anime.dto.SaveRatingRequest;
import com.anime.entity.RatingEntity;
import com.anime.service.RatingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/users/{userId}/ratings")
public class RatingController {

    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @PutMapping("/{animeId}")
    public ResponseEntity<?> saveRating(
            @PathVariable Long userId,
            @PathVariable Integer animeId,
            @RequestBody SaveRatingRequest request) {

        try {
            RatingEntity rating = ratingService.saveRating(
                    userId,
                    animeId,
                    request.score()
            );

            RatingResponse response = new RatingResponse(
                    rating.getUserId(),
                    rating.getAnimeId(),
                    rating.getScore()
            );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }
    @GetMapping
    public ResponseEntity<?> getUserRatings(
            @PathVariable Long userId) {

        try {
            List<RatingEntity> ratings =
                    ratingService.getUserRatings(userId);

            List<RatingResponse> responses = new ArrayList<>();

            for (RatingEntity rating : ratings) {
                responses.add(new RatingResponse(
                        rating.getUserId(),
                        rating.getAnimeId(),
                        rating.getScore()
                ));
            }

            return ResponseEntity.ok(responses);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }
    @DeleteMapping("/{animeId}")
    public ResponseEntity<Void> deleteRating(
            @PathVariable Long userId,
            @PathVariable Integer animeId) {

        try {
            ratingService.deleteRating(userId, animeId);

            return ResponseEntity.noContent().build();

        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }
}