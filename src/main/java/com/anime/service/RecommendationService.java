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

@Service
public class RecommendationService {

    private final SemanticEngine semanticEngine;
    private final HybridEngine hybridEngine;


    public RecommendationService(AnimeService animeService) throws IOException {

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
}