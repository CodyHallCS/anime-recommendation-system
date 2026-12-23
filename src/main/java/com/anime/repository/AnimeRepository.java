package com.anime.repository;

import com.anime.entity.AnimeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AnimeRepository extends JpaRepository<AnimeEntity, Integer> {
    @Query("select distinct a from AnimeEntity a left join fetch a.genres")
    List<AnimeEntity> findAllWithGenres();
}
