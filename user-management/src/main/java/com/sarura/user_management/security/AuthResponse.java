package com.sarura.user_management.security;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// @JsonInclude(NON_NULL) so POST /auth/refresh (which reuses this class but has no new
// refresh token to hand back - see AuthService.refreshAccessToken) serializes to just
// {"access_token": "..."} instead of also emitting "refresh_token": null.
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthResponse {

    @JsonProperty("access_token")
    private String token;

    @JsonProperty("refresh_token")
    private String refreshToken;
}
