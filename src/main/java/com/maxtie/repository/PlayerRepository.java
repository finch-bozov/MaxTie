package com.maxtie.repository;

import com.maxtie.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    Optional<Player> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    /** Case-insensitive search over display name and username, paginated. */
    org.springframework.data.domain.Page<Player> findByNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(
        String name, String username, org.springframework.data.domain.Pageable pageable);
}
