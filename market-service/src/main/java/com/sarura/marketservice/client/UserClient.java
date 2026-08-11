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
import org.springframework.web.util.UriComponentsBuilder;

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

    // Added for order creation: an Order's buyerEmail must be resolved from
    // the caller's own token (never trusted from the client), same as
    // getCurrentUserId above but returning the email instead of the id.
    // Mirrors notification-service's UserClient.getCurrentUserEmail(...).
    public String getCurrentUserEmail(String authToken) {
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
                return response.getBody().getData().getEmail();
            }

            throw new RuntimeException("Unable to fetch current user");

        } catch (Exception e) {
            throw new RuntimeException("Error fetching current user: " + e.getMessage(), e);
        }
    }

    // Added for the messaging module: resolving the OTHER participant of a
    // conversation from a caller-supplied id (e.g. a Product's ownerId) -
    // never trust a client-supplied email directly, always look identity up
    // server-side via user-management, same posture as every other lookup
    // in this class.
    public UserResponse.UserData getUserById(UUID id, String authToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", authToken);

            HttpEntity<Void> requestEntity = new HttpEntity<>(headers);
            String url = userServiceBaseUrl + "/api/v1/user/" + id;
            ResponseEntity<UserResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    requestEntity,
                    UserResponse.class
            );

            if (response.getBody() != null && response.getBody().getData() != null) {
                return response.getBody().getData();
            }

            throw new RuntimeException("Unable to fetch user by id");

        } catch (Exception e) {
            throw new RuntimeException("Error fetching user by id: " + e.getMessage(), e);
        }
    }

    // Used to enrich a conversation's "other participant" with a display
    // name for the conversation-list endpoint. Deliberately non-throwing -
    // returns null on any failure (unreachable user-management, unknown
    // email, etc.) so a lookup problem degrades to "show the email only"
    // instead of breaking the whole conversation list.
    public UserResponse.UserData getUserByEmail(String email, String authToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", authToken);

            HttpEntity<Void> requestEntity = new HttpEntity<>(headers);
            String url = UriComponentsBuilder.fromHttpUrl(userServiceBaseUrl + "/api/v1/user")
                    .queryParam("email", email)
                    .toUriString();
            ResponseEntity<UserResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    requestEntity,
                    UserResponse.class
            );

            if (response.getBody() != null && response.getBody().getData() != null) {
                return response.getBody().getData();
            }

            return null;

        } catch (Exception e) {
            return null;
        }
    }
}