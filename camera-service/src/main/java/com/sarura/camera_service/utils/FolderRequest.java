package com.sarura.camera_service.utils;

import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;

@Validated
public record FolderRequest(

        @NotBlank(message = "name is required")
        String name
) {
}
