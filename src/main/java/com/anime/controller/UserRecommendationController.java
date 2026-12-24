package com.anime.controller;

import com.anime.service.RecommendationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.NoSuchElementException;

@RestController
@RequestMapping("/users/{userId}/recommendations")
public class UserRecommendationController {

    private final RecommendationService recommendationService;

    public UserRecommendationController(
            RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public ResponseEntity<?> getRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int topN) {

        try {
            return ResponseEntity.ok(
                    recommendationService.recommendForUser(
                            userId, topN
                    )
            );

        } catch (NoSuchElementException e) {
            return ResponseEntity.notFound().build();

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(e.getMessage());

        } catch (IllegalStateException e) {
            return ResponseEntity.status(409)
                    .body(e.getMessage());
        }
    }
}