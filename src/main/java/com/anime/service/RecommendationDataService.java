package com.anime.service;

import com.anime.entity.GenreEntity;
import com.anime.model.Anime;
import com.anime.model.UserRating;
import com.anime.repository.AnimeRepository;
import com.anime.repository.RatingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class RecommendationDataService {
    private final AnimeRepository anime;
    private final RatingRepository ratings;

    public RecommendationDataService(AnimeRepository anime, RatingRepository ratings) {
        this.anime = anime;
        this.ratings = ratings;
    }

    public List<Anime> loadAnimeCatalog() {
        return anime.findAllWithGenres().stream()
                .map(row -> new Anime(
                        row.getAnimeId(),
                        row.getTitle(),
                        row.getGenres().stream()
                                .map(GenreEntity::getName)
                                .collect(Collectors.toSet()),
                        row.getSynopsis()))
                .toList();
    }

    public List<UserRating> loadUserRatings(Long userId) {
        return ratings.findByUserId(userId).stream()
                .map(row -> new UserRating(row.getAnimeId(), row.getScore()))
                .toList();
    }
}
