package com.anime.diagnostics;

import com.anime.service.RecommendationDataService;
import com.anime.service.RecommendationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Component
@Profile("check-recommendations")
public class RecommendationCheck implements CommandLineRunner {
    private final RecommendationDataService data;
    private final RecommendationService engine;
    private final Long userId;

    public RecommendationCheck(RecommendationDataService data, RecommendationService engine,
                               @Value("${check.user.id}") Long userId) {
        this.data = data;
        this.engine = engine;
        this.userId = userId;
    }

    @Override
    public void run(String... args) {
        var catalog = data.loadAnimeCatalog();
        var ratings = data.loadUserRatings(userId);
        System.out.printf("INPUT CHECK | anime = %d, userId = %d, ratings = %d%n",
                catalog.size(), userId, ratings.size());
        if (catalog.isEmpty() || ratings.isEmpty()) {
            throw new IllegalStateException("Missing catalog or ratings for the selected user");
        }
        var results = engine.recommendAnime(ratings, 10);
        System.out.println("RECOMMENDATION CHECK | results = " + results.size());
        Set<Integer> ratedIds = new HashSet<>();

        for (var rating : ratings) {
            ratedIds.add(rating.getAnimeId());
        }

        for (var result : results) {
            var anime = result.anime();

            System.out.printf("%s | %.4f | Already rated: %b%n",
                    anime.getTitle(),
                    result.score(),
                    ratedIds.contains(anime.getAnimeId()));
        }
    }
}
