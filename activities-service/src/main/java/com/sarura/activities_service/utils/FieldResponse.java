package com.sarura.activities_service.utils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record FieldResponse(
        Integer id,
        UUID ownerId,
        String name,
        List<GeoPoint> boundary,
        Double areaHectares,
        LocalDateTime createdAt
) {
}
