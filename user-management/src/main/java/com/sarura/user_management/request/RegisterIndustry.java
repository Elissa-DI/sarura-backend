package com.sarura.user_management.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class RegisterIndustry {

    @NotBlank
    private String fullName;

    @Email
    private String email;

    @NotBlank
    private String password;

    @Pattern(regexp = "[0-9]{9,12}")
    private String phone;

    private String description;
    private String address;
}
