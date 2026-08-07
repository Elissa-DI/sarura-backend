package com.sarura.user_management.entities;


import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;


@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Getter
@Setter
@Table(name = "app_user")
public class User  implements UserDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;
    private String fullName;
    private String email;
    private String password;

    @Enumerated(EnumType.STRING)
    private Role role;


    private String phone;
    private String description;
    private String address;

    /**
     * This pair is now used specifically for email verification codes (see
     * V4 migration). Password reset uses its own resetCode/resetCodeExpiresAt
     * pair below - kept separate so a pending email-verification code and a
     * pending password-reset code can never collide or overwrite each other.
     */
    @JsonIgnore
    @Column(name = "activation_code")
    private String activationCode;

    @JsonIgnore
    @Column(name = "activation_code_expires_at")
    private LocalDateTime activationCodeExpiresAt;

    @Builder.Default
    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    @JsonIgnore
    @Column(name = "reset_code")
    private String resetCode;

    @JsonIgnore
    @Column(name = "reset_code_expires_at")
    private LocalDateTime resetCodeExpiresAt;

    @Builder.Default
    @Column(name = "phone_verified", nullable = false)
    private boolean phoneVerified = false;

    @JsonIgnore
    @Column(name = "phone_verification_code")
    private String phoneVerificationCode;

    @JsonIgnore
    @Column(name = "phone_verification_code_expires_at")
    private LocalDateTime phoneVerificationCodeExpiresAt;

    @Builder.Default
    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;


    @OnDelete(action = OnDeleteAction.CASCADE)
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "profile_picture_id")
    private File profilePicture;


    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {

        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getUsername() {
        return email;
    }

    @JsonIgnore
    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}