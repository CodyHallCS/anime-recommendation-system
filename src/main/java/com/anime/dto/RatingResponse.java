package com.anime.dto;

public record RatingResponse(
        Long userId,
        Integer animeId,
        int score
) {
}
