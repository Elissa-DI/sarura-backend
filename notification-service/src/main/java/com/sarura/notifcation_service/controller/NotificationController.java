package com.sarura.notifcation_service.controller;


import com.sarura.notifcation_service.services.NotificationService;
import com.sarura.notifcation_service.entities.Notification;
import com.sarura.notifcation_service.entities.domain.ApiResponse;
import com.sarura.notifcation_service.user.UserClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final UserClient userClient;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Notification>>> getNotifications(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String email = resolveCallerEmail(authHeader);
        List<Notification> notifications = notificationService.getNotifications(email);
        return new ApiResponse<>(HttpStatus.OK,notifications,"Notifications Retrieved Successfully").toResponseEntity();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> deleteNotification(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable String id) {
        String email = resolveCallerEmail(authHeader);
        notificationService.deleteNotification(id, email);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    private String resolveCallerEmail(String authHeader) {
        if (authHeader == null || authHeader.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authorization header is required");
        }
        return userClient.getCurrentUserEmail(authHeader);
    }
}
