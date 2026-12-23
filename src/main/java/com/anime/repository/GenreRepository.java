package com.anime.repository;

import com.anime.entity.GenreEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GenreRepository
        extends JpaRepository<GenreEntity, Integer> {

    Optional<GenreEntity> findByName(String name);
}