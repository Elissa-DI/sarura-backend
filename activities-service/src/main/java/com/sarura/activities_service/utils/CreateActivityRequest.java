package com.sarura.activities_service.utils;

import com.sarura.activities_service.entities.ActivityStatus;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;
import java.util.Date;
import java.util.Locale;


@Validated
public record CreateActivityRequest(

        @NotNull(message = "title is required")
        String title,

        @NotNull(message = "Description  is required")
        String description,

        @NotNull(message = "Date is required")
        LocalDate date,
        ActivityStatus status
) {
}
