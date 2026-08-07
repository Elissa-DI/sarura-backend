package com.sarura.marketservice.client;

import com.sarura.marketservice.client.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserClient {

    private final RestTemplate restTemplate;

    @Value("${user.service.url:http://sarura-auth-ms:8822}")
    private String userServiceBaseUrl;

    public UUID getCurrentUserId(String authToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", authToken);

            HttpEntity<Void> requestEntity = new HttpEntity<>(headers);
            String url = userServiceBaseUrl + "/api/v1/user/me";
            ResponseEntity<UserResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    requestEntity,
                    UserResponse.class
            );

            if (response.getBody() != null && response.getBody().getData() != null) {
                return UUID.fromString(response.getBody().getData().getId());
            }

            throw new RuntimeException("Unable to fetch current user");

        } catch (Exception e) {
            throw new RuntimeException("Error fetching current user: " + e.getMessage(), e);
        }
    }
}