package com.sarura.user_management.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VerifyPhoneOtpRequest {

    @NotBlank
    private String otp;
}
