package com.sarura.camera_service.services;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sarura.camera_service.user.UserClient;
import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;

import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;


import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CameraService {

    private final S3Service s3Service;
    private final RestTemplate restTemplate;
    private final UserClient userClient;
    private final FolderService folderService;


    @Value("${ai.service.url}")
    private String aiDetectionUrl;

    public String uploadImage(MultipartFile file, String token, Integer folderId) {
        log.info("Token: {}" , token);
        UUID userId = userClient.getCurrentUserId(token);

        // Resolved outside the try/catch below on purpose: a bad/unowned folderId should
        // surface as FolderNotFoundException's real 404 (via GlobalExceptionHandler), not
        // get swallowed into the generic "Image upload failed" 500 that wraps S3/AI failures.
        // No folderId given -> resolve/bootstrap the caller's Default folder.
        Integer resolvedFolderId = folderId != null
                ? folderService.ownedFolder(folderId, userId).getId()
                : folderService.getOrCreateDefaultFolder(userId).getId();

        try {
            String imageUrl = s3Service.uploadImage(file, userId.toString(), resolvedFolderId);
            log.info("Image Url: {}",imageUrl);
            log.info("Image uploaded successfully");

            notifyAiDetectionService(imageUrl, token);
            return imageUrl;
        } catch (Exception e) {
            log.error("Failed to upload image: {}", e.getMessage());
            throw new RuntimeException("Image upload failed");
        }
    }

    private void notifyAiDetectionService(String imageUrl, String token){
        try {
            Map<String, String> payload = new HashMap<>();
            payload.put("image_url", imageUrl);

            HttpHeaders headers = new HttpHeaders();

            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", token);

            ObjectMapper objectMapper = new ObjectMapper();

            String jsonPayload = objectMapper.writeValueAsString(payload);
            log.info("Sending request to AI detection service: {}", payload);
            HttpEntity<String> request = new HttpEntity<>(jsonPayload, headers);


            ResponseEntity<String> response = restTemplate.postForEntity(aiDetectionUrl, request, String.class);

            log.info("AI Detection Response: {} - {}", response.getStatusCode(), response.getBody());
        } catch (Exception e) {
            log.error("Failed to notify AI detection service: {}", e.getMessage());
        }
    }


}
