package com.anime.entity;

import java.io.Serializable;

public record RatingId(Long userId, Integer animeId) implements Serializable {}
