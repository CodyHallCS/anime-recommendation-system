package com.anime.integration;

import com.anime.entity.UserEntity;
import com.anime.model.Anime;
import com.anime.repository.UserRepository;
import com.anime.service.AnimeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.MediaType;
import com.anime.repository.RatingRepository;
import com.anime.entity.RatingEntity;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional

class RatingIntegrationTest {
    @Autowired
    private RatingRepository ratingRepository;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private AnimeService animeService;

    private Long userId;

    @BeforeEach
    void setUp() {

        UserEntity user = userRepository.save(
                new UserEntity("Cody")
        );

        userId = user.getUserId();

        Anime anime = new Anime(
                16498,
                "Attack on Titan",
                Set.of("Action", "Drama"),
                "Humanity fights against Titans."
        );

        when(animeService.getAnimeById(16498))
                .thenReturn(anime);
    }
    @Test
    void shouldCreateRating() throws Exception {

        mockMvc.perform(put("/users/{userId}/ratings/{animeId}",
                        userId, 16498)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "score": 9
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.animeId").value(16498))
                .andExpect(jsonPath("$.score").value(9));
    }
    @Test
    void shouldUpdateExistingRating() throws Exception {

        mockMvc.perform(put("/users/{userId}/ratings/16498", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "score": 9
                    }
                    """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/users/{userId}/ratings/16498", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "score": 10
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.animeId").value(16498))
                .andExpect(jsonPath("$.score").value(10));

        List<RatingEntity> ratings = ratingRepository.findByUserId(userId);

        assertEquals(1, ratings.size());
        assertEquals(16498, ratings.getFirst().getAnimeId());
        assertEquals(10, ratings.getFirst().getScore());
    }
    @Test
    void shouldGetUserRatings() throws Exception {

        mockMvc.perform(put("/users/{userId}/ratings/16498", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "score": 9
                    }
                    """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/{userId}/ratings", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].animeId").value(16498))
                .andExpect(jsonPath("$[0].score").value(9));
    }
    @Test
    void shouldDeleteRating() throws Exception {

        mockMvc.perform(put("/users/{userId}/ratings/16498", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "score": 9
                    }
                    """))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/users/{userId}/ratings/16498", userId))
                .andExpect(status().is2xxSuccessful());

        List<RatingEntity> ratings = ratingRepository.findByUserId(userId);

        assertTrue(ratings.isEmpty());
    }
    @ParameterizedTest
    @ValueSource(ints = {0, 11})
    void shouldRejectInvalidScores(int score) throws Exception {

        mockMvc.perform(put("/users/{userId}/ratings/16498", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "score": %d
                    }
                    """.formatted(score)))
                .andExpect(status().isBadRequest());

        assertTrue(ratingRepository.findByUserId(userId).isEmpty());
    }
    @Test
    void shouldRejectNonexistentAnime() throws Exception {

        mockMvc.perform(put("/users/{userId}/ratings/999999", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "score": 9
                    }
                    """))
                .andExpect(status().isBadRequest());

        assertTrue(ratingRepository.findByUserId(userId).isEmpty());
    }
    @Test
    void shouldRejectNonexistentUser() throws Exception {

        mockMvc.perform(put("/users/{userId}/ratings/16498", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "score": 9
                    }
                    """))
                .andExpect(status().isBadRequest());

        assertTrue(ratingRepository.findByUserId(999999L).isEmpty());
    }

    @Test
    void shouldReturnNotFoundForNonexistentUser() throws Exception {

        mockMvc.perform(get("/users/{userId}/ratings", 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundWhenDeletingNonexistentRating() throws Exception {

        mockMvc.perform(delete("/users/{userId}/ratings/16498", userId))
                .andExpect(status().isNotFound());

        assertTrue(ratingRepository.findByUserId(userId).isEmpty());
    }
}