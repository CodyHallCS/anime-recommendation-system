package com.anime.data;

import com.anime.entity.AnimeEntity;
import com.anime.entity.GenreEntity;
import com.anime.model.Anime;
import com.anime.repository.AnimeRepository;
import com.anime.repository.GenreRepository;
import jakarta.persistence.EntityManager;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Component
@Profile("import-catalog")
public class CatalogImporter implements CommandLineRunner {
    private final AnimeRepository anime;
    private final GenreRepository genres;
    private final EntityManager em;
    private final JdbcTemplate jdbc;

    public CatalogImporter(AnimeRepository anime, GenreRepository genres,
                           EntityManager em, JdbcTemplate jdbc) {
        this.anime = anime;
        this.genres = genres;
        this.em = em;
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(String... args) throws Exception {
        var catalog = DataLoader.loadAnimeCatalog();
        Set<Integer> ids = new HashSet<>();
        Set<String> names = new TreeSet<>();
        int links = 0;
        for (Anime item : catalog) {
            String title = item.getTitle();
            if (!ids.add(item.getAnimeId()) || title == null || title.isBlank()
                    || item.getSynopsis() == null || item.getGenres().isEmpty()) {
                throw new IllegalArgumentException("Invalid or duplicate anime ID " + item.getAnimeId());
            }
            if (title.codePointCount(0, title.length()) > 255) {
                throw new IllegalArgumentException("Title exceeds 255 characters for ID " + item.getAnimeId());
            }
            names.addAll(item.getGenres());
            links += item.getGenres().size();
        }
        if (ids.size() != 2000 || names.size() != 18) {
            throw new IllegalStateException("Expected 2000 anime and 18 genres. Found "
                    + ids.size() + " anime and " + names.size() + " genres.");
        }

        Map<Integer, AnimeEntity> existing = new HashMap<>();
        for (AnimeEntity row : anime.findAllWithGenres()) {
            existing.put(row.getAnimeId(), row);
        }
        Map<String, GenreEntity> byName = new HashMap<>();
        for (GenreEntity row : genres.findAll()) {
            byName.put(row.getName(), row);
        }
        if (!ids.containsAll(existing.keySet()) || !names.containsAll(byName.keySet())) {
            throw new IllegalStateException("Database contains anime or genres outside this catalog. Review before importing.");
        }
        for (String name : names) {
            byName.computeIfAbsent(name, key -> genres.save(new GenreEntity(key)));
        }

        int inserted = 0;
        int updated = 0;
        for (Anime item : catalog) {
            Set<GenreEntity> mapped = new HashSet<>();
            for (String name : item.getGenres()) {
                mapped.add(byName.get(name));
            }
            AnimeEntity row = existing.get(item.getAnimeId());
            if (row == null) {
                em.persist(new AnimeEntity(item.getAnimeId(), item.getTitle(), item.getSynopsis(), mapped));
                inserted++;
            } else if (!row.getTitle().equals(item.getTitle())
                    || !row.getSynopsis().equals(item.getSynopsis()) || !row.getGenres().equals(mapped)) {
                row.updateCatalogData(item.getTitle(), item.getSynopsis(), mapped);
                updated++;
            }
        }
        em.flush();
        long total = anime.count();
        long genreCount = genres.count();
        long linkCount = jdbc.queryForObject("SELECT COUNT(*) FROM public.anime_genres", Long.class);
        if (total != ids.size() || genreCount != names.size() || linkCount != links) {
            throw new IllegalStateException("Catalog verification failed. Rolling back.");
        }
        System.out.printf("CATALOG CHECK | anime = %d, genres = %d, links = %d%n",
                total, genreCount, linkCount);
        System.out.printf("CATALOG CHECK | inserted = %d, updated = %d, unchanged = %d%n",
                inserted, updated, existing.size() - updated);
    }
}
