package com.sarura.marketservice.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class UserResponse {
    private String timeStamp;
    private String status;
    private UserData data;
    private String message;


    @Data
    public static class UserData {
        private String id;
        private String fullName;
        private String email;
        private String role;
    }
}


