package com.anime.service;

import com.anime.entity.RatingEntity;
import com.anime.entity.RatingId;
import com.anime.repository.RatingRepository;
import com.anime.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

import java.util.Optional;

@Service
public class RatingService {

    private final RatingRepository ratingRepository;
    private final UserRepository userRepository;
    private final AnimeService animeService;

    public RatingService(RatingRepository ratingRepository,
                         UserRepository userRepository,
                         AnimeService animeService) {
        this.ratingRepository = ratingRepository;
        this.userRepository = userRepository;
        this.animeService = animeService;
    }

    @Transactional
    public RatingEntity saveRating(Long userId,
                                   Integer animeId,
                                   Integer score) {

        if (score == null) {
            throw new IllegalArgumentException(
                    "Score is required"
            );
        }

        if (!userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "User does not exist"
            );
        }

        if (animeService.getAnimeById(animeId) == null) {
            throw new IllegalArgumentException(
                    "Anime does not exist"
            );
        }

        RatingId ratingId = new RatingId(userId, animeId);

        Optional<RatingEntity> existingRating =
                ratingRepository.findById(ratingId);

        if (existingRating.isPresent()) {
            RatingEntity rating = existingRating.get();
            rating.setScore(score);

            return ratingRepository.save(rating);
        }

        RatingEntity newRating =
                new RatingEntity(userId, animeId, score);

        return ratingRepository.save(newRating);
    }
    @Transactional(readOnly = true)
    public List<RatingEntity> getUserRatings(Long userId) {

        if (!userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "User does not exist"
            );
        }

        return ratingRepository.findByUserId(userId);
    }
    @Transactional
    public void deleteRating(Long userId, Integer animeId) {

        RatingId ratingId = new RatingId(userId, animeId);

        if (!ratingRepository.existsById(ratingId)) {
            throw new IllegalArgumentException(
                    "Rating does not exist"
            );
        }

        ratingRepository.deleteById(ratingId);
    }
}