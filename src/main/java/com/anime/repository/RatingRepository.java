package com.anime.repository;

import com.anime.entity.RatingEntity;
import com.anime.entity.RatingId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RatingRepository extends JpaRepository<RatingEntity, RatingId> {
    List<RatingEntity> findByUserId(Long userId);
}
