package com.anime.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "ratings")
@IdClass(RatingId.class)
public class RatingEntity {
    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    @Column(name = "anime_id")
    private Integer animeId;

    @Column(nullable = false)
    private int score;

    protected RatingEntity() {}

    public RatingEntity(Long userId, Integer animeId, int score) {
        this.userId = userId;
        this.animeId = animeId;
        setScore(score);
    }

    public void setScore(int score) {
        if (score < 1 || score > 10) {
            throw new IllegalArgumentException("Score must be between 1 and 10");
        }
        this.score = score;
    }

    public Long getUserId() { return userId; }
    public Integer getAnimeId() { return animeId; }
    public int getScore() { return score; }
}
