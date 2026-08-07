package com.sarura.camera_service.controller;

import com.sarura.camera_service.domains.ApiResponse;
import com.sarura.camera_service.services.FolderService;
import com.sarura.camera_service.utils.FolderRequest;
import com.sarura.camera_service.utils.FolderResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/folders")
public class FolderController {

    private final FolderService folderService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<FolderResponse>>> getFolders(
            @RequestHeader("Authorization") String token
    ) {
        return new ApiResponse<>(HttpStatus.OK, "Folders retrieved successfully", folderService.getFolders(token))
                .toResponseEntity();
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FolderResponse>> createFolder(
            @Valid @RequestBody FolderRequest request,
            @RequestHeader("Authorization") String token
    ) {
        return new ApiResponse<>(HttpStatus.CREATED, "Folder created successfully", folderService.createFolder(request, token))
                .toResponseEntity();
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<FolderResponse>> renameFolder(
            @PathVariable Integer id,
            @Valid @RequestBody FolderRequest request,
            @RequestHeader("Authorization") String token
    ) {
        return new ApiResponse<>(HttpStatus.OK, "Folder renamed successfully", folderService.renameFolder(id, request, token))
                .toResponseEntity();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Object>> deleteFolder(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String token
    ) {
        folderService.deleteFolder(id, token);
        return new ApiResponse<>(HttpStatus.OK, "Folder deleted successfully", null).toResponseEntity();
    }
}
