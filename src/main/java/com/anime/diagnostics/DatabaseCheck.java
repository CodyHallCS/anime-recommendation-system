package com.anime.diagnostics;

import com.anime.repository.AnimeRepository;
import com.anime.repository.GenreRepository;
import com.anime.repository.RatingRepository;
import com.anime.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("db-check")
public class DatabaseCheck implements CommandLineRunner {
    private final AnimeRepository anime;
    private final GenreRepository genres;
    private final UserRepository users;
    private final RatingRepository ratings;
    private final JdbcTemplate jdbc;

    public DatabaseCheck(AnimeRepository anime, GenreRepository genres,
                         UserRepository users, RatingRepository ratings, JdbcTemplate jdbc) {
        this.anime = anime;
        this.genres = genres;
        this.users = users;
        this.ratings = ratings;
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        String identity = jdbc.queryForObject("""
                SELECT is_identity FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = 'users'
                AND column_name = 'user_id'
                """, String.class);
        System.out.println("DB CHECK | users.user_id identity = " + identity);
        System.out.printf("DB CHECK | anime = %d, genres = %d, users = %d, ratings = %d%n",
                anime.count(), genres.count(), users.count(), ratings.count());
        System.out.println("DB CHECK | anime loaded with genre join = "
                + anime.findAllWithGenres().size());
    }
}
