package com.maxtie.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RegisterRequest(
    @NotBlank String username,
    @NotBlank String password,
    @NotBlank String name,
    String email,
    String firstName,
    String lastName,
    Integer age,
    String[] preferredPositions,
    String region
) {}
