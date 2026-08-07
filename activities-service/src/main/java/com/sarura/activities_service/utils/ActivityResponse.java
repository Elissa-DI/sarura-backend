package com.sarura.activities_service.utils;

import com.sarura.activities_service.entities.ActivityStatus;

import java.time.LocalDate;
import java.util.UUID;

public record ActivityResponse(
        Integer id,
        UUID ownerId,
        String title,
        String description,
        LocalDate date,
        ActivityStatus status
) {

}
