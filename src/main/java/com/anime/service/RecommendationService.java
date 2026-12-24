package com.anime.service;

import com.anime.data.DataLoader;
import com.anime.engine.SemanticEngine;
import com.anime.model.SimilarityResult;
import org.springframework.stereotype.Service;
import com.anime.engine.GenreEngine;
import com.anime.engine.HybridEngine;
import com.anime.model.Anime;
import com.anime.model.RecommendationResult;
import com.anime.model.UserRating;

import java.io.IOException;
import java.util.List;
import com.anime.repository.UserRepository;
import java.util.NoSuchElementException;

@Service
public class RecommendationService {

    private final SemanticEngine semanticEngine;
    private final HybridEngine hybridEngine;
    private final RecommendationDataService dataService;
    private final UserRepository userRepository;


    public RecommendationService(
            AnimeService animeService,
            RecommendationDataService dataService,
            UserRepository userRepository) throws IOException {

        this.dataService = dataService;
        this.userRepository = userRepository;

        List<Anime> catalog = animeService.getAllAnime();

        this.semanticEngine = new SemanticEngine(
                catalog,
                DataLoader.loadAnimeEmbeddings()
        );

        GenreEngine genreEngine = new GenreEngine(catalog);

        this.hybridEngine = new HybridEngine(
                genreEngine,
                semanticEngine,
                catalog
        );
    }

    public List<SimilarityResult> findSimilarAnime(int animeId, int topN) {
        return semanticEngine.findSimilarAnime(animeId, topN);
    }
    public List<RecommendationResult> recommendAnime(
            List<UserRating> ratings, int topN) {
        return hybridEngine.recommendAnime(ratings, topN);
    }
    public List<RecommendationResult> recommendForUser(
            Long userId, int topN) {

        if (!userRepository.existsById(userId)) {
            throw new NoSuchElementException(
                    "User does not exist"
            );
        }

        if (topN < 1 || topN > 100) {
            throw new IllegalArgumentException(
                    "topN must be between 1 and 100"
            );
        }

        List<UserRating> ratings =
                dataService.loadUserRatings(userId);

        if (ratings.isEmpty()) {
            throw new IllegalStateException(
                    "User must rate at least one anime"
            );
        }

        return recommendAnime(ratings, topN);
    }
}