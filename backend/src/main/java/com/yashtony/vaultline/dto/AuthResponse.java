package com.yashtony.vaultline.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds
) {
    public static AuthResponse of(String access, String refresh, long expiresInSeconds) {
        return new AuthResponse(access, refresh, "Bearer", expiresInSeconds);
    }
}
