package com.sarura.user_management.security;

import com.sarura.user_management.entities.RefreshToken;
import com.sarura.user_management.entities.User;
import com.sarura.user_management.exceptions.BadRequestException;
import com.sarura.user_management.exceptions.EmailNotVerifiedException;
import com.sarura.user_management.exceptions.InvalidRefreshTokenException;
import com.sarura.user_management.exceptions.UserNotFoundException;
import com.sarura.user_management.repository.RefreshTokenRepository;
import com.sarura.user_management.repository.UserRepository;
import com.sarura.user_management.request.LoginRequest;
import com.sarura.user_management.utils.Utility;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

import static com.sarura.user_management.utils.Utility.isCodeValid;


@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    // How long a refresh token stays valid after being issued (see signin()). Kept as a
    // local constant rather than config since nothing else in this pass needed it
    // configurable - easy to promote to a @Value later if that changes.
    private static final long REFRESH_TOKEN_VALIDITY_DAYS = 30;

    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final UserDetailServiceImpl userDetailService;
    private final JwtService jwtService;
    private final MailService mailService;
    private final RefreshTokenRepository refreshTokenRepository;




   /*
    public ResponseEntity<AuthResponse> verifyOtp(String email, String otp){
        if (!otpStore.containsKey(email) || !otpStore.get(email).equals(otp)){
            throw new IllegalArgumentException("Invalid or expired OTP");
        }

        User user = tempUserStore.remove(email);

        if (user == null) {
            throw new UserNotFoundException("User not found for verification");
        }

        otpStore.remove(email);

        user.setVerified(true);

        userRepository.save(user);

     otpStore.remove(email);

        ////         Authenticate the user
        UserDetails userDetails= userDetailService.loadUserByUsername(user.getEmail());

        Authentication authentication= new UsernamePasswordAuthenticationToken(
                userDetails,
                user.getPassword(),
                userDetails.getAuthorities()
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

//        Generate the token
        Map<String,Object> claims= new HashMap<>();
        claims.put("email",userDetails.getUsername());

        String token = jwtService.generateToken(claims,userDetails);
        AuthResponse authResponse= new AuthResponse(token);

        return ResponseEntity.ok().body(authResponse);


    }


    */


    /*
    It verifies the OTP sent to the email while logging in to the application
     */


//    public ResponseEntity<AuthResponse> verifyLoginOtp(String email, String otp){
//
//        String storedOtp= otpStore.get(email);
//        if (storedOtp == null || !storedOtp.equals(otp)){
//            throw new IllegalArgumentException("Invalid or expired OTP");
//        }
//
//        otpStore.remove(email);
//
//
//
//    }



    public AuthResponse signin(LoginRequest loginRequest) throws Exception {
       User user= userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new UserNotFoundException("User not found"));

       if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())){
           throw new BadRequestException("Invalid email or password! Please try again");
       }

        if (!user.isEmailVerified()){
            throw new EmailNotVerifiedException("Please verify your email before logging in");
        }
        // Note: intentionally NOT gating login on phoneVerified here - there is no real
        // SMS provider wired up in this system yet (see sendPhoneOtp below), so requiring
        // phone verification at login would lock every user out.

        // Generate and send OTP
        /*
        String otp = OtpUtils.generateOtp();
        otpStore.put(loginRequest.email(), otp);

        String subject = "Your OTP for Login";
        String message = "Dear " + user.getFullName() +
                ",\n\nYour OTP for login is: " + otp +
                "\n\nThank you for logging in!";
        emailService.sendEmail(user.getEmail(), subject, message);

      */




        UserDetails userDetails= userDetailService.loadUserByUsername(loginRequest.getEmail());
        Authentication authentication= new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        Map<String,Object> claims= new HashMap<>();
        claims.put("email",userDetails.getUsername());
        String token= jwtService.generateToken(claims,userDetails);

        String refreshTokenValue = issueRefreshToken(user.getEmail());

        return new AuthResponse(token, refreshTokenValue);

    }

    /**
     * Generates a new opaque (non-JWT) refresh token, persists it, and returns its raw
     * value. Not cryptographically derived from anything user-specific - just two
     * concatenated random UUIDs (~244 bits of randomness), which is more than enough
     * entropy for a bearer token that's also independently checked against the DB
     * (existence + revoked + expiry) on every use.
     */
    private String issueRefreshToken(String userEmail) {
        String refreshTokenValue = UUID.randomUUID().toString() + UUID.randomUUID().toString();

        RefreshToken refreshToken = RefreshToken.builder()
                .token(refreshTokenValue)
                .userEmail(userEmail)
                .expiresAt(LocalDateTime.now().plusDays(REFRESH_TOKEN_VALIDITY_DAYS))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);

        return refreshTokenValue;
    }

    /**
     * Backs POST /api/v1/auth/refresh. Validates the presented opaque refresh token
     * (exists, not revoked, not expired) and, if valid, issues a brand new access-token
     * JWT via the same JwtService.generateToken(...) login already uses - no duplicated
     * token-issuing logic.
     *
     * Deliberately does NOT rotate the refresh token itself (issue a new one / revoke
     * this one) on every refresh - that would require also returning the new refresh
     * token value in this endpoint's response and the mobile client persisting it on
     * every silent refresh, which is real added complexity for a first pass. A
     * non-rotating refresh token that can still be explicitly revoked wholesale at
     * logout time (see logoutUser below) is a real improvement over today's "no refresh
     * token at all", without expanding this endpoint's response shape beyond
     * {access_token}.
     */
    public AuthResponse refreshAccessToken(String refreshTokenValue){
        RefreshToken refreshToken = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(() -> new InvalidRefreshTokenException("Invalid refresh token"));

        if (refreshToken.isRevoked()){
            throw new InvalidRefreshTokenException("Refresh token has been revoked");
        }

        if (refreshToken.getExpiresAt().isBefore(LocalDateTime.now())){
            throw new InvalidRefreshTokenException("Refresh token has expired");
        }

        UserDetails userDetails = userDetailService.loadUserByUsername(refreshToken.getUserEmail());
        Map<String,Object> claims = new HashMap<>();
        claims.put("email", userDetails.getUsername());
        String newAccessToken = jwtService.generateToken(claims, userDetails);

        return new AuthResponse(newAccessToken, null);
    }


    public ResponseEntity<?> logoutUser(HttpServletRequest request){

        try {
            SecurityContextHolder.clearContext();
            String authHeader= request.getHeader(HttpHeaders.AUTHORIZATION);

            if (authHeader != null && authHeader.startsWith("Bearer ")){
                String token= authHeader.substring(7);

                try {
                    jwtService.invalidateToken(token);
                } catch (Exception e) {
                    log.warn("Failed to blacklist access token during logout: {}", e.getMessage());
                }

                // Also revoke this user's refresh token(s) - a blacklisted access token
                // alone would still let the client silently mint a fresh one via
                // /auth/refresh right after "logging out".
                try {
                    String email = jwtService.extractUsername(token);
                    List<RefreshToken> activeRefreshTokens = refreshTokenRepository.findByUserEmailAndRevokedFalse(email);
                    activeRefreshTokens.forEach(rt -> rt.setRevoked(true));
                    refreshTokenRepository.saveAll(activeRefreshTokens);
                } catch (Exception e) {
                    log.warn("Failed to revoke refresh tokens during logout: {}", e.getMessage());
                }
            }
        }
        catch (Exception e){
            System.out.println("Exception: " + e);
        }
        return ResponseEntity.ok().body("Logged out successfully");

    }


    public void  initiatePasswordReset(String email){
       Optional<User> _user= this.userRepository.findByEmail(email);

       // Deliberately do not throw when the email isn't registered - throwing here would
       // let a caller enumerate which emails have accounts. Just silently no-op instead;
       // the controller's response message stays generic either way.
       if(_user.isPresent()){
           User user = _user.get();
           user.setResetCode(Utility.generateAuthCode());
           user.setResetCodeExpiresAt(LocalDateTime.now().plusMinutes(15));
           userRepository.save(user);

           try {
               this.mailService.initiatePasswordResetEmail(user.getEmail(), user.getFullName(), user.getResetCode());
           } catch (Exception e) {
               log.warn("Failed to send password reset email to {}: {}", user.getEmail(), e.getMessage());
           }
       }
    }


    public void  resetPassword(String email,String verificationCode, String newPassword){
        User user= this.userRepository.findByEmail(email).orElseThrow(
                () -> new UserNotFoundException("User not found"));


     if (user.getResetCode() != null && isCodeValid(user.getResetCode(),verificationCode) && user.getResetCodeExpiresAt() != null
             && user.getResetCodeExpiresAt().isAfter(LocalDateTime.now())){
         user.setPassword(passwordEncoder.encode(newPassword));
         user.setResetCode(null);
         user.setResetCodeExpiresAt(null);
         this.userRepository.save(user);

         try {
             this.mailService.sendPasswordResetSuccessEmail(user.getEmail(), user.getFullName());
         } catch (Exception e) {
             log.warn("Failed to send password reset confirmation email to {}: {}", user.getEmail(), e.getMessage());
         }

     } else{
         throw new BadRequestException("Invalid or expired verification code");
     }




    }

    public void verifyEmail(String email, String code){
        User user = this.userRepository.findByEmail(email).orElseThrow(
                () -> new UserNotFoundException("User not found"));

        if (user.getActivationCode() == null || !isCodeValid(user.getActivationCode(), code)
                || user.getActivationCodeExpiresAt() == null
                || user.getActivationCodeExpiresAt().isBefore(LocalDateTime.now())){
            throw new BadRequestException("Invalid or expired verification code");
        }

        user.setEmailVerified(true);
        user.setActivationCode(null);
        user.setActivationCodeExpiresAt(null);
        this.userRepository.save(user);
    }

    public void resendVerification(String email){
        Optional<User> _user = this.userRepository.findByEmail(email);

        // Same reasoning as initiatePasswordReset: no exception / no signal either way,
        // so callers can't use this endpoint to discover whether an email is registered
        // or already verified.
        if (_user.isEmpty() || _user.get().isEmailVerified()){
            return;
        }

        User user = _user.get();
        user.setActivationCode(Utility.generateAuthCode());
        user.setActivationCodeExpiresAt(LocalDateTime.now().plusMinutes(15));
        this.userRepository.save(user);

        try {
            this.mailService.sendVerificationEmail(user.getEmail(), user.getFullName(), user.getActivationCode());
        } catch (Exception e) {
            log.warn("Failed to send verification email to {}: {}", user.getEmail(), e.getMessage());
        }
    }

    public void sendPhoneOtp(String email){
        User user = this.userRepository.findByEmail(email).orElseThrow(
                () -> new UserNotFoundException("User not found"));

        String otp = String.format("%06d", new Random().nextInt(1000000));
        user.setPhoneVerificationCode(otp);
        user.setPhoneVerificationCodeExpiresAt(LocalDateTime.now().plusMinutes(10));
        this.userRepository.save(user);

        // There is no SMS provider configured in this codebase yet - log it clearly so it's
        // obvious in every environment (including production) that this is NOT real delivery.
        log.info("[DEV-ONLY] Phone OTP for {}: {} (expires in 10 min) - wire in a real SMS provider (Twilio/Vonage/AWS SNS) to actually deliver this)", email, otp);
    }

    public void verifyPhoneOtp(String email, String otp){
        User user = this.userRepository.findByEmail(email).orElseThrow(
                () -> new UserNotFoundException("User not found"));

        if (user.getPhoneVerificationCode() == null || !isCodeValid(user.getPhoneVerificationCode(), otp)
                || user.getPhoneVerificationCodeExpiresAt() == null
                || user.getPhoneVerificationCodeExpiresAt().isBefore(LocalDateTime.now())){
            throw new BadRequestException("Invalid or expired OTP");
        }

        user.setPhoneVerified(true);
        user.setPhoneVerificationCode(null);
        user.setPhoneVerificationCodeExpiresAt(null);
        this.userRepository.save(user);
    }


}
