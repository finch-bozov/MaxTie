package com.maxtie.repository;

import com.maxtie.entity.BootsPhoto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;

public interface BootsPhotoRepository extends JpaRepository<BootsPhoto, Long> {

    /** A player's boots-photo history, newest first. */
    List<BootsPhoto> findByPlayer_IdOrderBySetAtDesc(Long playerId);

    /** True if the player already set a boots photo at or after the given instant (used for the 1/day limit). */
    boolean existsByPlayer_IdAndSetAtGreaterThanEqual(Long playerId, OffsetDateTime since);
}
