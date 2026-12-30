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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RatingIntegrationTest {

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
                .andExpect(status().isOk());
    }
}