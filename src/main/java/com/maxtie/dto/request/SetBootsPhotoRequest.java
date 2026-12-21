package com.maxtie.dto.request;

import jakarta.validation.constraints.NotBlank;

/** Body for setting the current football-boots photo. The URL comes from a prior
 *  upload to /api/uploads/image (which already enforces JPG/PNG and the 2MB cap). */
public record SetBootsPhotoRequest(
    @NotBlank String url,
    /** Optional CSS object-position, e.g. "40% 70%". */
    String position
) {}
