package com.sarura.user_management.request;


import com.sarura.user_management.entities.File;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

@Data
@Validated
public class RegisterRequest{
        @NotBlank
        private String fullName;

        @Email
        private String email;

        @NotBlank
        private String password;

        @Pattern(regexp = "[0-9]{9,12}")
        private String phone;

}
