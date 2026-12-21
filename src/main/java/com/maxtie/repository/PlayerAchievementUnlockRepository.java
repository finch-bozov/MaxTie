package com.maxtie.repository;

import com.maxtie.entity.PlayerAchievementUnlock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlayerAchievementUnlockRepository
    extends JpaRepository<PlayerAchievementUnlock, PlayerAchievementUnlock.Id> {

    List<PlayerAchievementUnlock> findByPlayerId(Long playerId);
}
