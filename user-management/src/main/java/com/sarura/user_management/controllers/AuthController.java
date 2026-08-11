package com.sarura.user_management.controllers;

import com.sarura.user_management.entities.domain.ApiResponse;
import com.sarura.user_management.request.InitiatePasswordResetRequest;
import com.sarura.user_management.request.RefreshTokenRequest;
import com.sarura.user_management.request.ResendVerificationRequest;
import com.sarura.user_management.request.ResetPasswordRequest;
import com.sarura.user_management.request.VerifyEmailRequest;
import com.sarura.user_management.request.VerifyPhoneOtpRequest;
import com.sarura.user_management.security.AuthResponse;
import com.sarura.user_management.security.AuthService;
import com.sarura.user_management.request.LoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;


@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@AllArgsConstructor
public class AuthController {

    private final AuthService authService;



    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> authenticate(
            @RequestBody LoginRequest loginRequest
    ) throws Exception {
        AuthResponse response= authService.signin(loginRequest);

        return new ApiResponse<>(HttpStatus.OK,response,"User successfully logged in").toResponseEntity();
    }


    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request
    ){
        AuthResponse response = authService.refreshAccessToken(request.getRefreshToken());
        return new ApiResponse<>(HttpStatus.OK,response,"Access token refreshed successfully").toResponseEntity();
    }


    @PostMapping("/logout")
    public ResponseEntity<?> logoutUser(
            HttpServletRequest request
    ){
        ResponseEntity<?> response = authService.logoutUser(request);
        return response;
    }


    @PutMapping("/initiate-password-reset")
    public ApiResponse<Object> initiatePasswordReset(@Valid @RequestBody InitiatePasswordResetRequest initiatePasswordResetRequest){

        authService.initiatePasswordReset(initiatePasswordResetRequest.getEmail());
        return  new ApiResponse<>(HttpStatus.OK,null,"Password reset email sent successfully");

    }

    @PutMapping("/reset-password")
    public ApiResponse<Object> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ){
        authService.resetPassword(request.getEmail(),request.getVerificationCode(),request.getNewPassword());
        return new ApiResponse<>(HttpStatus.OK,null,"Password reset  successfully");
    }

    @PostMapping("/verify-email")
    public ApiResponse<Object> verifyEmail(@Valid @RequestBody VerifyEmailRequest request){
        authService.verifyEmail(request.getEmail(), request.getCode());
        return new ApiResponse<>(HttpStatus.OK,null,"Email verified successfully");
    }

    @PostMapping("/resend-verification")
    public ApiResponse<Object> resendVerification(@Valid @RequestBody ResendVerificationRequest request){
        authService.resendVerification(request.getEmail());
        return new ApiResponse<>(HttpStatus.OK,null,"If an account with that email exists and isn't verified yet, a new code has been sent");
    }

    @PostMapping("/send-phone-otp")
    public ApiResponse<Object> sendPhoneOtp(){
        String callerEmail = resolveCallerEmail();
        authService.sendPhoneOtp(callerEmail);
        return new ApiResponse<>(HttpStatus.OK,null,"OTP sent successfully");
    }

    @PostMapping("/verify-phone-otp")
    public ApiResponse<Object> verifyPhoneOtp(@Valid @RequestBody VerifyPhoneOtpRequest request){
        String callerEmail = resolveCallerEmail();
        authService.verifyPhoneOtp(callerEmail, request.getOtp());
        return new ApiResponse<>(HttpStatus.OK,null,"Phone verified successfully");
    }

    private String resolveCallerEmail(){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication.getPrincipal() instanceof String)){
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            return userDetails.getUsername();
        }
        throw new org.springframework.security.access.AccessDeniedException("No authenticated user found");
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
