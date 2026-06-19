package org.dev.documindai.auth.dto;

import org.dev.documindai.user.Role;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        String email,
        Role role
) {
}

