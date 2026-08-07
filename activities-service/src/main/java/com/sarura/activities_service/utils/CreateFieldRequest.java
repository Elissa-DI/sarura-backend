package com.sarura.activities_service.utils;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
public record CreateFieldRequest(

        @NotBlank(message = "name is required")
        String name,

        @Size(min = 3, message = "boundary must have at least 3 points to form a polygon")
        List<GeoPoint> boundary
) {
}
