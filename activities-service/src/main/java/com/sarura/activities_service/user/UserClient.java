package com.sarura.activities_service.user;

import com.sarura.activities_service.entities.domain.ApiResponse;
import com.sarura.activities_service.exceptions.UpstreamAuthException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class UserClient {

    private final RestTemplate restTemplate;

    @Value("${user.service.url:http://sarura-auth-ms:8822}")
    private String userServiceBaseUrl;

    public ApiResponse<UserResponse> getCurrentUser(String authToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", authToken);

            HttpEntity<?> requestEntity = new HttpEntity<>(headers);
            String url = userServiceBaseUrl + "/api/v1/user/me";

            ResponseEntity<ApiResponse<UserResponse>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    requestEntity,
                    new ParameterizedTypeReference<ApiResponse<UserResponse>>() {}
            );

            if (response.getBody() != null) {
                return response.getBody();
            }

            throw new RuntimeException("Unable to fetch current user");

        } catch (HttpClientErrorException.Unauthorized e) {
            throw new UpstreamAuthException("Session expired or invalid - please log in again");
        } catch (Exception e) {
            throw new RuntimeException("Error fetching current user: " + e.getMessage(), e);
        }
    }
}