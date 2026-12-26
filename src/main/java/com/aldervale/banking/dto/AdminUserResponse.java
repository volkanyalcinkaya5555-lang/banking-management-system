package com.aldervale.banking.dto;

import com.aldervale.banking.entity.Role;
import com.aldervale.banking.entity.User;
import java.time.LocalDateTime;

public record AdminUserResponse(Long id, String fullName, String email, Role role, boolean enabled,
                                LocalDateTime createdAt) {

    public static AdminUserResponse from(User user) {
        return new AdminUserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(),
                user.isEnabled(), user.getCreatedAt());
    }
}
