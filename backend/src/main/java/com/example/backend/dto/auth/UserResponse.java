package com.example.backend.dto.auth;

import com.example.backend.entity.Role;
import com.example.backend.entity.User;

public record UserResponse(Long id, String name, String surname, String email, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getSurname(), user.getEmail(), user.getRole());
    }
}
