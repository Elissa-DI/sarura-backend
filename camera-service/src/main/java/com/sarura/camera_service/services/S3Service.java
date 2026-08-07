package com.sarura.camera_service.services;


import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.DeleteObjectsRequest;
import com.amazonaws.services.s3.model.ListObjectsV2Request;
import com.amazonaws.services.s3.model.ListObjectsV2Result;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.S3ObjectSummary;
import com.sarura.camera_service.user.UserClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class S3Service {
    private final AmazonS3 s3Client;
    private final UserClient userClient;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Value("${aws.s3.region}")
    private String region;

    @Value("${aws.s3.secret-key}")
    private String secretKey;

    @Value("${aws.s3.access-key}")
    private String accessKey;




    public String uploadImage(MultipartFile file, String userId, Integer folderId) {

        try {

            String fileName = UUID.randomUUID() + "-" + file.getOriginalFilename();
            String fileKey = "users" + "/" + userId + "/" + folderId + "/" + fileName;

            log.info("Uploading file with key: {}", fileKey);
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentType(file.getContentType());
            metadata.setContentLength(file.getSize());

            s3Client.putObject(bucketName, fileKey, file.getInputStream(), metadata);
            return s3Client.getUrl(bucketName, fileKey).toString();
        } catch (Exception e) {
            log.error("Error uploading file: {}", e.getMessage());
            throw new RuntimeException("S3 upload failed");
        }
    }

    // Kept for callers that don't care about folders - lists across every folder
    // under this user's prefix (the "All Images" view).
    public List<String> listImages(String token) {
        return listImages(token, null);
    }

    public List<String> listImages(String token, Integer folderId) {
        UUID authenticatedUserId = userClient.getCurrentUserId(token);
        String userPrefix = folderId != null
                ? "users" + "/" + authenticatedUserId + "/" + folderId + "/"
                : "users" + "/" + authenticatedUserId + "/";
        ListObjectsV2Result result = s3Client.listObjectsV2(bucketName, userPrefix);
        return result.getObjectSummaries()
                .stream()
                .map(S3ObjectSummary::getKey)
                .map(key -> s3Client.getUrl(bucketName, key).toString())
                .collect(Collectors.toList());
    }

    // Bulk-deletes every S3 object under this user/folder's prefix - used when a
    // Folder row is deleted so images don't become orphaned, unreachable-but-still-billed
    // objects in the bucket.
    public void deleteObjectsWithPrefix(UUID userId, Integer folderId) {
        String prefix = "users" + "/" + userId + "/" + folderId + "/";
        ListObjectsV2Request request = new ListObjectsV2Request()
                .withBucketName(bucketName)
                .withPrefix(prefix);

        ListObjectsV2Result result;
        do {
            result = s3Client.listObjectsV2(request);

            List<DeleteObjectsRequest.KeyVersion> keys = result.getObjectSummaries()
                    .stream()
                    .map(summary -> new DeleteObjectsRequest.KeyVersion(summary.getKey()))
                    .collect(Collectors.toCollection(ArrayList::new));

            if (!keys.isEmpty()) {
                DeleteObjectsRequest deleteRequest = new DeleteObjectsRequest(bucketName).withKeys(keys);
                s3Client.deleteObjects(deleteRequest);
                log.info("Deleted {} S3 object(s) under prefix {}", keys.size(), prefix);
            }

            request.setContinuationToken(result.getNextContinuationToken());
        } while (result.isTruncated());
    }


}

