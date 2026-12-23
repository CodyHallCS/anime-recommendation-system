package com.anime.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "genres")
public class GenreEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "genre_id")
    private Integer genreId;

    @Column(name = "name", length = 50, unique = true, nullable = false)
    private String name;

    protected GenreEntity() {
    }

    public GenreEntity(String name) {
        this.name = name;
    }

    public Integer getGenreId() {
        return genreId;
    }

    public String getName() {
        return name;
    }
}