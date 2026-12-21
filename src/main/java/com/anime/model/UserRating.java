package com.anime.model;

public class UserRating {
    private final int animeId;
    private final int score;

    public UserRating(int animeId, int score){
        this.animeId = animeId;
        if (score < 1 || score > 10){
            throw new IllegalArgumentException("Invalid Rating");
        }
        this.score = score;
    }
    public int getAnimeId(){
        return animeId;
    }
    public int getScore(){
        return score;
    }
}
