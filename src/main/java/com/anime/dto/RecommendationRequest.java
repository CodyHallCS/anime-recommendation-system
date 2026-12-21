package com.anime.dto;

import java.util.List;

public record RecommendationRequest(List<RatingRequest> ratings) {
}
