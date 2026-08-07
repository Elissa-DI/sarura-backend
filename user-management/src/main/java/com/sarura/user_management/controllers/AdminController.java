package com.sarura.user_management.controllers;


import com.sarura.user_management.entities.Role;
import com.sarura.user_management.entities.User;
import com.sarura.user_management.entities.domain.ApiResponse;
import com.sarura.user_management.request.CreateAdminRequest;
import com.sarura.user_management.request.UpdateUserRequest;
import com.sarura.user_management.services.impl.UserServiceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/user/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserServiceImpl userService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<User>>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Role role
    ) {
        Page<User> response = userService.getAllUsers(page, size, role);
        return new ApiResponse<>(HttpStatus.OK, response, "Users retrieved successfully").toResponseEntity();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<User>> getUserById(@PathVariable UUID id) {
        User response = userService.getUserById(id);
        return new ApiResponse<>(HttpStatus.OK, response, "User retrieved successfully").toResponseEntity();
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<User>> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        User response = userService.updateUserByAdmin(id, request);
        return new ApiResponse<>(HttpStatus.OK, response, "User updated successfully").toResponseEntity();
    }

    @PutMapping("/{id}/role")
    public ResponseEntity<ApiResponse<User>> updateUserRole(
            @PathVariable UUID id,
            @RequestParam Role role
    ) {
        User response = userService.changeUserRole(id, role);
        return new ApiResponse<>(HttpStatus.OK, response, "User role updated successfully").toResponseEntity();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<User>> disableUser(@PathVariable UUID id) {
        User response = userService.disableUser(id);
        return new ApiResponse<>(HttpStatus.OK, response, "User disabled successfully").toResponseEntity();
    }

    @PutMapping("/{id}/enable")
    public ResponseEntity<ApiResponse<User>> enableUser(@PathVariable UUID id) {
        User response = userService.enableUser(id);
        return new ApiResponse<>(HttpStatus.OK, response, "User enabled successfully").toResponseEntity();
    }

    @PostMapping("/create-admin")
    public ResponseEntity<ApiResponse<User>> createAdmin(@Valid @RequestBody CreateAdminRequest request) {
        User response = userService.createAdmin(request);
        return new ApiResponse<>(HttpStatus.CREATED, response, "Admin successfully created").toResponseEntity();
    }
}
