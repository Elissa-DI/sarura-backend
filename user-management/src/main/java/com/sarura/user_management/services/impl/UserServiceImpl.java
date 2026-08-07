package com.sarura.user_management.services.impl;


import com.sarura.user_management.entities.File;
import com.sarura.user_management.entities.Role;
import com.sarura.user_management.entities.User;
import com.sarura.user_management.enums.EFileSizeType;
import com.sarura.user_management.enums.EFileStatus;
import com.sarura.user_management.exceptions.BadRequestException;
import com.sarura.user_management.exceptions.UserExistsException;
import com.sarura.user_management.exceptions.UserNotFoundException;
import com.sarura.user_management.repository.FileRepository;
import com.sarura.user_management.repository.UserRepository;
import com.sarura.user_management.request.ChangePasswordRequest;
import com.sarura.user_management.request.CreateAdminRequest;
import com.sarura.user_management.request.RegisterIndustry;
import com.sarura.user_management.request.UpdateUserRequest;
import com.sarura.user_management.security.AuthResponse;
import com.sarura.user_management.security.JwtService;
import com.sarura.user_management.security.MailService;
import com.sarura.user_management.security.UserDetailServiceImpl;
import com.sarura.user_management.services.UserService;
import com.sarura.user_management.request.RegisterRequest;
import com.sarura.user_management.utils.Utility;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl  implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserDetailServiceImpl userDetailService;
    private final JwtService jwtService;
    private final FileRepository fileRepository;
    private final MailService mailService;

    /*
     * UserRepository is declared as JpaRepository<User, Integer> even though User's real
     * @Id is a UUID (a pre-existing mismatch, out of scope for this change since
     * repository/UserRepository.java isn't in this task's allowed file list). That means
     * userRepository.findById(UUID) doesn't compile. EntityManager#find is used instead for
     * the admin/self-service UUID-based lookups added below.
     */
    @PersistenceContext
    private EntityManager entityManager;

    private static final int EMAIL_VERIFICATION_CODE_VALID_MINUTES = 15;


     /*
    It creates a new user
    it gets the registration request data and then OTP is sent to the email used  while registering
     */


    private final String uploadDir = "uploads";


    @Override
    public User createFarmer(RegisterRequest registerRequest){

//        Checking if the user already exists
        Optional<User> existingUser= userRepository.findByEmail(registerRequest.getEmail());
        if (existingUser.isPresent()){
            throw new UserExistsException("User already exists");
        }


//        Create a new temporary user
        String verificationCode = Utility.generateAuthCode();
        User user= User
                .builder()
                .fullName(registerRequest.getFullName())
                .email(registerRequest.getEmail())
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .role(Role.FARMER)
                .phone(registerRequest.getPhone())
                .emailVerified(false)
                .activationCode(verificationCode)
                .activationCodeExpiresAt(LocalDateTime.now().plusMinutes(EMAIL_VERIFICATION_CODE_VALID_MINUTES))
                .build();

       User saved = userRepository.save(user);
       sendVerificationEmailSafely(saved.getEmail(), saved.getFullName(), verificationCode);
       return saved;



    }

    @Override
    public User createIndustry(RegisterIndustry registerRequest){

//        Checking if the user already exists
        Optional<User> existingUser= userRepository.findByEmail(registerRequest.getEmail());
        if (existingUser.isPresent()){
            throw new UserExistsException("User already exists");
        }


//        Create a new temporary user
        String verificationCode = Utility.generateAuthCode();
        User user= User
                .builder()
                .fullName(registerRequest.getFullName())
                .email(registerRequest.getEmail())
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .role(Role.BUYER)
                .phone(registerRequest.getPhone())
                .address(registerRequest.getAddress())
                .description(registerRequest.getDescription())
                .emailVerified(false)
                .activationCode(verificationCode)
                .activationCodeExpiresAt(LocalDateTime.now().plusMinutes(EMAIL_VERIFICATION_CODE_VALID_MINUTES))
                .build();

        User saved = userRepository.save(user);
        sendVerificationEmailSafely(saved.getEmail(), saved.getFullName(), verificationCode);
        return saved;




    }


    public  User getUserByEmail(String email){
        return userRepository.findByEmail(email).orElseThrow(
                () -> new UserNotFoundException("User not found")
        );
    }

    @Override
    public Page<User> getBuyers(int page , int size) {
        Pageable pageable= PageRequest.of(page,size);
        return  this.userRepository.findUserByRole(pageable, Role.BUYER);
    }

    @Override
    public Page<User> searchUsers(String query, int page, int size) {
        Pageable pageable= PageRequest.of(page,size);
        return this.userRepository.searchUser(pageable,query);
    }

    // ---------------------------------------------------------------------
    // Admin operations
    // ---------------------------------------------------------------------

    @Override
    public Page<User> getAllUsers(int page, int size, Role role) {
        Pageable pageable = PageRequest.of(page, size);
        if (role != null) {
            return userRepository.findUserByRole(pageable, role);
        }
        return userRepository.findAll(pageable);
    }

    @Override
    public User getUserById(UUID id) {
        User user = entityManager.find(User.class, id);
        if (user == null) {
            throw new UserNotFoundException("User not found");
        }
        return user;
    }

    @Override
    public User updateUserByAdmin(UUID id, UpdateUserRequest request) {
        User user = getUserById(id);
        applyProfileUpdate(user, request);
        return userRepository.save(user);
    }

    @Override
    public User changeUserRole(UUID id, Role role) {
        User user = getUserById(id);
        if (user.getRole() == Role.ADMIN && role != Role.ADMIN && countAdmins() <= 1) {
            throw new BadRequestException("Cannot remove the last admin account");
        }
        user.setRole(role);
        return userRepository.save(user);
    }

    @Override
    public User disableUser(UUID id) {
        User user = getUserById(id);
        if (user.getRole() == Role.ADMIN && countAdmins() <= 1) {
            throw new BadRequestException("Cannot remove the last admin account");
        }
        user.setEnabled(false);
        return userRepository.save(user);
    }

    @Override
    public User enableUser(UUID id) {
        User user = getUserById(id);
        user.setEnabled(true);
        return userRepository.save(user);
    }

    @Override
    public User createAdmin(CreateAdminRequest request) {
        Optional<User> existingUser = userRepository.findByEmail(request.getEmail());
        if (existingUser.isPresent()) {
            throw new UserExistsException("User already exists");
        }

        User admin = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.ADMIN)
                .emailVerified(true)
                .phoneVerified(true)
                .enabled(true)
                .build();

        return userRepository.save(admin);
    }

    // ---------------------------------------------------------------------
    // Self-service operations
    // ---------------------------------------------------------------------

    @Override
    public User updateProfile(String email, UpdateUserRequest request) {
        User user = getUserByEmail(email);
        applyProfileUpdate(user, request);
        return userRepository.save(user);
    }

    @Override
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = getUserByEmail(email);
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private void applyProfileUpdate(User user, UpdateUserRequest request) {
        user.setFullName(request.getFullName());
        user.setPhone(request.getPhone());
        user.setAddress(request.getAddress());
        user.setDescription(request.getDescription());
    }

    private long countAdmins() {
        return userRepository.findUserByRole(PageRequest.of(0, 1), Role.ADMIN).getTotalElements();
    }

    // The user row is already committed by this point (userRepository.save() runs in
    // its own transaction) - an SMTP failure here must not 500 the whole registration
    // and strand a valid, already-created account. The user can always retry via
    // POST /auth/resend-verification once mail delivery is fixed.
    private void sendVerificationEmailSafely(String email, String fullName, String verificationCode) {
        try {
            mailService.sendVerificationEmail(email, fullName, verificationCode);
        } catch (Exception e) {
            log.warn("Failed to send verification email to {}: {}", email, e.getMessage());
        }
    }

}
