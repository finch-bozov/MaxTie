package com.maxtie.dto.response;

import com.maxtie.enums.PlayerRole;

import java.util.Set;

public record PlayerResponse(
    Long id,
    String username,
    String name,
    String email,
    String firstName,
    String lastName,
    Integer age,
    String[] preferredPositions,
    String region,
    String photo,
    String photoPosition,
    String footballBootsPhoto,
    String footballBootsPhotoPosition,
    Set<PlayerRole> roles,
    Double averageRating,
    Long ratingCount,
    PlayerStatsResponse stats
) {}
