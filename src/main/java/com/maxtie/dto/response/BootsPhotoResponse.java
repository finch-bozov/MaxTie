package com.maxtie.dto.response;

import java.time.OffsetDateTime;

/** One entry in a player's boots-photo archive. */
public record BootsPhotoResponse(
    Long id,
    String url,
    OffsetDateTime setAt
) {}
