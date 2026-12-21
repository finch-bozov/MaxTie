package com.maxtie.dto.request;

public record UpdateProfileRequest(
    String name,
    String email,
    String firstName,
    String lastName,
    Integer age,
    String region,
    String[] preferredPositions,
    String photo,
    String photoPosition
) {}
