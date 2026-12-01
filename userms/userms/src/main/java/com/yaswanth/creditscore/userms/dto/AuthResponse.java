package com.yaswanth.creditscore.userms.dto;

public class AuthResponse {
    private final String accessToken;
    private final UserDTO user;

    public AuthResponse(String accessToken, UserDTO user) {
        this.accessToken = accessToken;
        this.user = user;
    }

    public String getAccessToken() { return accessToken; }
    public UserDTO getUser() { return user; }
}
