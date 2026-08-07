package com.sarura.camera_service.controller;


import com.sarura.camera_service.domains.ApiResponse;
import com.sarura.camera_service.services.CameraService;
import com.sarura.camera_service.services.S3Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.http.parser.Authorization;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;


@Slf4j
@RestController
@RequestMapping("/api/v1/image")
@RequiredArgsConstructor
public class CameraController {
    private final CameraService cameraService;
    private final S3Service s3Service;


    @PostMapping("/upload")
    public ResponseEntity<String> uploadImage(
            @RequestParam("image") MultipartFile image,
            @RequestParam(required = false) Integer folderId,
            @RequestHeader("Authorization") String authHeader
            ){

        return  ResponseEntity.ok(cameraService.uploadImage(image, authHeader, folderId));
     }

     @GetMapping("/download")
     public ApiResponse<Object> getImageUrls(
             @RequestParam(required = false) Integer folderId,
             @RequestHeader("Authorization") String token
     ){
        List<String> images= s3Service.listImages(token, folderId);
        return new ApiResponse<>(HttpStatus.OK,"Images retrieved successfully",images);
     }



}
