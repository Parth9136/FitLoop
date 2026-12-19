package com.fitloop.auth.dto;

import java.util.List;

public record AuthResponse(
        String accessToken,
        Long userId,
        String email,
        List<String> roles
) {
}
