package com.sarura.user_management.services;


import com.sarura.user_management.entities.Role;
import com.sarura.user_management.entities.User;
import com.sarura.user_management.request.ChangePasswordRequest;
import com.sarura.user_management.request.CreateAdminRequest;
import com.sarura.user_management.request.RegisterIndustry;
import com.sarura.user_management.request.UpdateUserRequest;
import com.sarura.user_management.security.AuthResponse;
import com.sarura.user_management.request.RegisterRequest;
import org.springframework.data.domain.Page;

import java.util.Optional;
import java.util.UUID;

public interface UserService {
    User createFarmer(RegisterRequest request);
    User createIndustry(RegisterIndustry registerIndustryRequest);

    User getUserByEmail(String email);
    Page<User> getBuyers(int page, int size );
    Page<User> searchUsers(String query, int page, int size);

    // Admin operations
    Page<User> getAllUsers(int page, int size, Role role);
    User getUserById(UUID id);
    User updateUserByAdmin(UUID id, UpdateUserRequest request);
    User changeUserRole(UUID id, Role role);
    User disableUser(UUID id);
    User enableUser(UUID id);
    User createAdmin(CreateAdminRequest request);

    // Self-service operations
    User updateProfile(String email, UpdateUserRequest request);
    void changePassword(String email, ChangePasswordRequest request);

}
