package com.anime.entity;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "anime")
public class AnimeEntity {
    @Id
    @Column(name = "anime_id")
    private Integer animeId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String synopsis;

    @ManyToMany
    @JoinTable(name = "anime_genres",
            joinColumns = @JoinColumn(name = "anime_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id"))
    private Set<GenreEntity> genres = new HashSet<>();

    protected AnimeEntity() {}

    public AnimeEntity(Integer animeId, String title, String synopsis, Set<GenreEntity> genres) {
        this.animeId = animeId;
        updateCatalogData(title, synopsis, genres);
    }

    public void updateCatalogData(String title, String synopsis, Set<GenreEntity> genres) {
        this.title = title;
        this.synopsis = synopsis;
        this.genres.clear();
        this.genres.addAll(genres);
    }

    public Integer getAnimeId() { return animeId; }
    public String getTitle() { return title; }
    public String getSynopsis() { return synopsis; }
    public Set<GenreEntity> getGenres() { return Set.copyOf(genres); }
}
