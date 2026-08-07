package com.sarura.user_management.controllers;


import com.sarura.user_management.entities.User;
import com.sarura.user_management.entities.domain.ApiResponse;
import com.sarura.user_management.request.ChangePasswordRequest;
import com.sarura.user_management.request.RegisterIndustry;
import com.sarura.user_management.request.UpdateUserRequest;
import com.sarura.user_management.security.AuthResponse;
import com.sarura.user_management.services.impl.UserServiceImpl;
import com.sarura.user_management.request.RegisterRequest;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/user")
@AllArgsConstructor

public class UsersController {

    private final UserServiceImpl userService;

    @PostMapping("/create-farmer")
    public ResponseEntity<ApiResponse<User>> createFarmer(
            @RequestBody RegisterRequest registerRequest
            ) {
        User userResponse= userService.createFarmer(registerRequest);
        return new ApiResponse<>(HttpStatus.CREATED,userResponse,"Farmer successfully registered").toResponseEntity();
    }
    @PostMapping("/create-industry")
    public ResponseEntity<ApiResponse<User>> createBuyer(
            @RequestBody RegisterIndustry registerIndustryRequest
    ) {
        User userResponse= userService.createIndustry(registerIndustryRequest);
        return new ApiResponse<>(HttpStatus.CREATED,userResponse,"Industry successfully registered").toResponseEntity();
    }


    @GetMapping("/me")
    public ResponseEntity<ApiResponse<User>> getCurrentUser(){
        Authentication authentication= SecurityContextHolder.getContext().getAuthentication();

        System.out.println(authentication);

        if (authentication != null && authentication.isAuthenticated()
                && !(authentication.getPrincipal() instanceof  String)){
            UserDetails userDetails= (UserDetails) authentication.getPrincipal();
            User user= userService.getUserByEmail(userDetails.getUsername());
            return new ApiResponse<>(HttpStatus.OK,user,"Current User retrieved successfully").toResponseEntity();
        }
        else {
            log.warn("No authenticated user found");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @GetMapping("/buyers")
    public ResponseEntity<ApiResponse<Page<User>>> getBuyers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<User> response = userService.getBuyers(page, size);
        return new ApiResponse<>(HttpStatus.OK,response,"Buyers retrieved successfully").toResponseEntity();
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<User>>> searchUsers(
            @RequestParam int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam String q
    ) {
        Page<User> response = userService.searchUsers(q, page, size);
        return new ApiResponse<>(HttpStatus.OK,response,"Users searching is done successfully").toResponseEntity();
    }

    @GetMapping("")
    public ResponseEntity<ApiResponse<User>> getUserByEmail(@RequestParam  String email){
        User response= userService.getUserByEmail(email);
        return  new ApiResponse<>(HttpStatus.OK,response,"User retrieved successfully").toResponseEntity();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<User>> getUserById(@PathVariable UUID id){
        User response = userService.getUserById(id);
        return new ApiResponse<>(HttpStatus.OK,response,"User retrieved successfully").toResponseEntity();
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<User>> updateCurrentUser(@Valid @RequestBody UpdateUserRequest request){
        Authentication authentication= SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated()
                && !(authentication.getPrincipal() instanceof  String)){
            UserDetails userDetails= (UserDetails) authentication.getPrincipal();
            User user= userService.updateProfile(userDetails.getUsername(), request);
            return new ApiResponse<>(HttpStatus.OK,user,"Profile updated successfully").toResponseEntity();
        }
        else {
            log.warn("No authenticated user found");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @PutMapping("/change-password")
    public ResponseEntity<ApiResponse<Object>> changePassword(@Valid @RequestBody ChangePasswordRequest request){
        Authentication authentication= SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated()
                && !(authentication.getPrincipal() instanceof  String)){
            UserDetails userDetails= (UserDetails) authentication.getPrincipal();
            userService.changePassword(userDetails.getUsername(), request);
            return new ApiResponse<>(HttpStatus.OK,null,"Password changed successfully").toResponseEntity();
        }
        else {
            log.warn("No authenticated user found");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }



/*
    @PostMapping("/verify-otp")
   public ResponseEntity<?> verifyOTP(
           @RequestParam String email,
           @RequestParam String otp
   ){
        return new ApiResponse<>(HttpStatus.OK,authService.verifyOtp(email,otp),"Account Verified SUccessfully").toResponseEntity();

   }




    @PostMapping("/verify-login-otp")
    public ResponseEntity<?> verifyLoginOTP(
            @RequestParam String email,
            @RequestParam String otp
    ){
        return new ApiResponse<>(HttpStatus.OK,authService.verifyLoginOtp(email,otp),"Account Verified SUccessfully").toResponseEntity();

    }

     */
}
