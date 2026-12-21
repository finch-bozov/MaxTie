package com.maxtie.dto.request;

/** Update just a photo's CSS object-position ("<x>% <y>%"). Does not count as a new photo. */
public record PhotoPositionRequest(
    String position
) {}
