package com.sarura.camera_service.mappers;

import com.sarura.camera_service.entities.Folder;
import com.sarura.camera_service.utils.FolderRequest;
import com.sarura.camera_service.utils.FolderResponse;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class FolderMapper {

    public Folder toFolder(FolderRequest request, UUID ownerId) {
        return Folder.builder()
                .ownerId(ownerId)
                .name(request.name().trim())
                .isDefault(false)
                .createdAt(LocalDateTime.now())
                .build();
    }

    public FolderResponse fromFolder(Folder folder) {
        return new FolderResponse(
                folder.getId(),
                folder.getName(),
                folder.isDefault(),
                folder.getCreatedAt()
        );
    }
}
