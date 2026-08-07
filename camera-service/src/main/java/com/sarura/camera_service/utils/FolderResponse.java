package com.sarura.camera_service.utils;

import java.time.LocalDateTime;

public record FolderResponse(
        Integer id,
        String name,
        boolean isDefault,
        LocalDateTime createdAt
) {
}
