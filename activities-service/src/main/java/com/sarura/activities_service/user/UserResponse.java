package com.sarura.activities_service.user;

import lombok.Data;

import java.util.UUID;

@Data
public class UserResponse {

    private UUID id;
    private String fullName;
    private String email;

}
