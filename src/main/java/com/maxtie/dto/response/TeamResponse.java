package com.maxtie.dto.response;

import java.util.List;

public record TeamResponse(
    Long id,
    String name,
    String logo,
    Long createdById,
    boolean openForApplications,
    List<PlayerResponse> players
) {}
