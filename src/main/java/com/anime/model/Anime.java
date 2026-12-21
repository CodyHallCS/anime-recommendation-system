package com.anime.model;

import java.util.Set;

public class Anime {

    private final int animeId;
    private final String title;
    private final Set<String> genres;
    private final String synopsis;

    public Anime(int animeId, String title, Set<String> genres, String synopsis){
        this.animeId = animeId;
        this.genres = Set.copyOf(genres);
        this.title = title;
        this.synopsis = synopsis;
    }
    public int getAnimeId(){
        return animeId;
    }
    public String getTitle(){
        return title;
    }

    public Set<String> getGenres() {
        return genres;
    }
    public String getSynopsis(){
        return synopsis;
    }
}
