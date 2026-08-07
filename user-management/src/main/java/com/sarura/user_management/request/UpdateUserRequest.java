package com.sarura.user_management.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UpdateUserRequest {

    @NotBlank
    private String fullName;

    @Pattern(regexp = "[0-9]{9,12}")
    private String phone;

    private String address;
    private String description;
}
