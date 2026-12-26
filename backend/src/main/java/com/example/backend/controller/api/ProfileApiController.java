package com.example.backend.controller.api;

import com.example.backend.dto.auth.UserResponse;
import com.example.backend.dto.profile.ChangePasswordRequest;
import com.example.backend.dto.profile.UpdateProfileRequest;
import com.example.backend.entity.User;
import com.example.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
public class ProfileApiController {

    private final UserService userService;

    public ProfileApiController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me(@AuthenticationPrincipal UserDetails principal) {
        return UserResponse.from(currentUser(principal));
    }

    @PutMapping
    public UserResponse update(@AuthenticationPrincipal UserDetails principal,
                               @Valid @RequestBody UpdateProfileRequest request) {
        User user = userService.updateProfile(currentUser(principal), request.name(), request.surname());
        return UserResponse.from(user);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal UserDetails principal,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(currentUser(principal), request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    private User currentUser(UserDetails principal) {
        return userService.getByEmail(principal.getUsername());
    }
}
