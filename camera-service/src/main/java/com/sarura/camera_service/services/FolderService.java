package com.sarura.camera_service.services;

import com.sarura.camera_service.entities.Folder;
import com.sarura.camera_service.exceptions.BadRequestException;
import com.sarura.camera_service.exceptions.FolderNotFoundException;
import com.sarura.camera_service.mappers.FolderMapper;
import com.sarura.camera_service.repository.FolderRepository;
import com.sarura.camera_service.user.UserClient;
import com.sarura.camera_service.utils.FolderRequest;
import com.sarura.camera_service.utils.FolderResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FolderService {

    private static final String DEFAULT_FOLDER_NAME = "Default";

    private final FolderRepository folderRepository;
    private final FolderMapper folderMapper;
    private final S3Service s3Service;
    private final UserClient userClient;

    public List<FolderResponse> getFolders(String token) {
        UUID ownerId = userClient.getCurrentUserId(token);
        List<Folder> folders = folderRepository.findByOwnerId(ownerId);

        // Bootstrap-on-first-access: a caller with zero folders gets a "Default"
        // one lazily created here, rather than requiring a separate signup-time hook.
        if (folders.isEmpty()) {
            folders = List.of(getOrCreateDefaultFolder(ownerId));
        }

        return folders.stream().map(folderMapper::fromFolder).collect(Collectors.toList());
    }

    public FolderResponse createFolder(FolderRequest request, String token) {
        UUID ownerId = userClient.getCurrentUserId(token);
        String name = request.name().trim();

        if (folderRepository.existsByOwnerIdAndNameIgnoreCase(ownerId, name)) {
            throw new BadRequestException("A folder with this name already exists");
        }

        Folder saved = folderRepository.save(folderMapper.toFolder(request, ownerId));
        return folderMapper.fromFolder(saved);
    }

    public FolderResponse renameFolder(Integer id, FolderRequest request, String token) {
        UUID ownerId = userClient.getCurrentUserId(token);
        Folder folder = ownedFolder(id, ownerId);
        String name = request.name().trim();

        if (folderRepository.existsByOwnerIdAndNameIgnoreCaseAndIdNot(ownerId, name, id)) {
            throw new BadRequestException("A folder with this name already exists");
        }

        folder.setName(name);
        return folderMapper.fromFolder(folderRepository.save(folder));
    }

    public void deleteFolder(Integer id, String token) {
        UUID ownerId = userClient.getCurrentUserId(token);
        Folder folder = ownedFolder(id, ownerId);

        if (folder.isDefault()) {
            throw new BadRequestException("Default folder cannot be deleted");
        }

        s3Service.deleteObjectsWithPrefix(ownerId, folder.getId());
        folderRepository.delete(folder);
    }

    // Idempotent: returns the owner's existing Default folder, or creates it if this
    // is their first-ever folder access. Shared by getFolders()'s bootstrap-on-list
    // and by CameraService's upload-with-no-folderId resolution, so both paths land
    // on exactly the same Default folder rather than risking two "Default" rows.
    public Folder getOrCreateDefaultFolder(UUID ownerId) {
        return folderRepository.findByOwnerIdAndIsDefaultTrue(ownerId)
                .orElseGet(() -> folderRepository.save(
                        Folder.builder()
                                .ownerId(ownerId)
                                .name(DEFAULT_FOLDER_NAME)
                                .isDefault(true)
                                .createdAt(LocalDateTime.now())
                                .build()
                ));
    }

    // Same "not found" for wrong-owner as for missing - don't leak whether a given
    // folder id belongs to someone else (matches activities-service's FieldService.ownedField()).
    public Folder ownedFolder(Integer id, UUID ownerId) {
        Folder folder = folderRepository.findById(id)
                .orElseThrow(() -> new FolderNotFoundException("Folder not found"));

        if (!folder.getOwnerId().equals(ownerId)) {
            throw new FolderNotFoundException("Folder not found");
        }
        return folder;
    }
}
