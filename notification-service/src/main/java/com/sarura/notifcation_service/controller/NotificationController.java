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

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Notification>> markAsRead(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable String id) {
        String email = resolveCallerEmail(authHeader);
        Notification updated = notificationService.markAsRead(id, email);
        return new ApiResponse<>(HttpStatus.OK, updated, "Notification marked as read").toResponseEntity();
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String email = resolveCallerEmail(authHeader);
        notificationService.markAllAsRead(email);
        // Explicit <Void> witness on both the constructor and the method's
        // return type - a bare diamond `new ApiResponse<>(..., null, ...)`
        // infers T=Object here (from the null argument), and
        // ResponseEntity<ApiResponse<Object>> does NOT satisfy
        // ResponseEntity<ApiResponse<?>> (generics are invariant, and that
        // invariance applies at this nested position even though a bare
        // `ApiResponse<?> x = new ApiResponse<Object>(...)` would be fine) -
        // this was a real compile error, not just a style nit.
        return new ApiResponse<Void>(HttpStatus.OK, null, "All notifications marked as read").toResponseEntity();
    }

    private String resolveCallerEmail(String authHeader) {
        if (authHeader == null || authHeader.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authorization header is required");
        }
        return userClient.getCurrentUserEmail(authHeader);
    }
}
