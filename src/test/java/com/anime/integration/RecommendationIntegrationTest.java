package com.anime.integration;

import com.anime.entity.RatingEntity;
import com.anime.entity.UserEntity;
import com.anime.model.Anime;
import com.anime.model.RecommendationResult;
import com.anime.repository.RatingRepository;
import com.anime.repository.UserRepository;
import com.anime.service.AnimeService;
import com.anime.service.RecommendationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RecommendationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RatingRepository ratingRepository;

    @Autowired
    private RecommendationService recommendationService;

    @TestBean
    private AnimeService animeService;

    private Long userId;

    static AnimeService animeService() {

        AnimeService service = mock(AnimeService.class);

        Anime attackOnTitan = new Anime(
                16498,
                "Attack on Titan",
                Set.of("Action", "Drama"),
                "Humanity fights against Titans."
        );

        Anime deathNote = new Anime(
                1535,
                "Death Note",
                Set.of("Thriller", "Psychological"),
                "A student discovers a supernatural notebook."
        );

        Anime naruto = new Anime(
                20,
                "Naruto",
                Set.of("Action", "Adventure"),
                "A young ninja dreams of becoming Hokage."
        );

        when(service.getAllAnime())
                .thenReturn(List.of(attackOnTitan, deathNote, naruto));

        when(service.getAnimeById(16498)).thenReturn(attackOnTitan);
        when(service.getAnimeById(1535)).thenReturn(deathNote);
        when(service.getAnimeById(20)).thenReturn(naruto);

        return service;
    }

    @BeforeEach
    void setUp() {

        UserEntity user = userRepository.save(
                new UserEntity("Cody")
        );

        userId = user.getUserId();
    }

    @Test
    void shouldGenerateRecommendationsThroughAPI() throws Exception {

        mockMvc.perform(post("/api/recommendations")
                        .param("topN", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "ratings": [
                                        {
                                            "animeId": 16498,
                                            "score": 9
                                        }
                                    ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void shouldRecommendUsingStoredRatings() {

        ratingRepository.save(
                new RatingEntity(userId, 16498, 9)
        );

        List<RecommendationResult> results =
                recommendationService.recommendForUser(userId, 10);

        assertEquals(2, results.size());
    }

    @Test
    void shouldRespectRecommendationLimit() {

        ratingRepository.save(
                new RatingEntity(userId, 16498, 9)
        );

        List<RecommendationResult> results =
                recommendationService.recommendForUser(userId, 1);

        assertEquals(1, results.size());
    }

    @Test
    void shouldRejectUserWithoutRatings() {

        assertThrows(IllegalStateException.class,
                () -> recommendationService.recommendForUser(userId, 10));
    }

    @Test
    void shouldRejectNonexistentUser() {

        assertThrows(NoSuchElementException.class,
                () -> recommendationService.recommendForUser(999999L, 10));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 101})
    void shouldRejectInvalidTopN(int topN) {

        assertThrows(IllegalArgumentException.class,
                () -> recommendationService.recommendForUser(userId, topN));
    }
}