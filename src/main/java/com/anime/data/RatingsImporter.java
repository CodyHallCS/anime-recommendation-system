package com.anime.data;

import com.anime.entity.RatingEntity;
import com.anime.entity.UserEntity;
import com.anime.repository.RatingRepository;
import com.anime.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Component
@Profile("import-ratings")
public class RatingsImporter implements CommandLineRunner {
    private static final String USERNAME = "cody_personal";
    private static final int EXPECTED = 164;
    private final UserRepository users;
    private final RatingRepository ratings;

    public RatingsImporter(UserRepository users, RatingRepository ratings) {
        this.users = users;
        this.ratings = ratings;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(String... args) throws Exception {
        Map<Integer, Integer> scores = new HashMap<>();
        for (var rating : DataLoader.loadUserRatings()) {
            int id = rating.getAnimeId();
            int score = rating.getScore();
            if (score < 1 || score > 10 || scores.putIfAbsent(id, score) != null) {
                throw new IllegalArgumentException("Invalid or duplicate rating for anime " + id);
            }
        }
        if (scores.size() != EXPECTED) {
            throw new IllegalStateException("Expected " + EXPECTED + " ratings, found " + scores.size());
        }

        var existing = users.findByUsername(USERNAME);
        UserEntity user = existing.orElseGet(() -> users.save(new UserEntity(USERNAME)));
        Long userId = user.getUserId();
        if (existing.isEmpty()) {
            // The database foreign key rejects unknown anime IDs.
            ratings.saveAllAndFlush(scores.entrySet().stream()
                    .map(entry -> new RatingEntity(userId, entry.getKey(), entry.getValue()))
                    .toList());
        }

        Map<Integer, Integer> stored = new HashMap<>();
        for (RatingEntity row : ratings.findByUserId(userId)) {
            stored.put(row.getAnimeId(), row.getScore());
        }
        if (!stored.equals(scores)) {
            throw new IllegalStateException("Ratings differ for " + USERNAME
                    + ". Import stopped without overwriting existing scores.");
        }
        System.out.printf("RATINGS CHECK | username = %s, userId = %d, verified = %d, inserted = %d%n",
                USERNAME, userId, stored.size(), existing.isEmpty() ? stored.size() : 0);
    }
}
