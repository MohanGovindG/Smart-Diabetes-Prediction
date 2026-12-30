package com.diabetes.controller;

import com.diabetes.dto.ProfileDtos.ProfileRequest;
import com.diabetes.dto.ProfileDtos.ProfileResponse;
import com.diabetes.entity.User;
import com.diabetes.service.AuthService;
import com.diabetes.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final AuthService authService;
    private final ProfileService profileService;

    public ProfileController(AuthService authService, ProfileService profileService) {
        this.authService = authService;
        this.profileService = profileService;
    }

    @GetMapping
    public ResponseEntity<ProfileResponse> getProfile(Authentication auth) {
        User user = authService.getRequiredUserByEmail(auth.getName());
        return ResponseEntity.ok(profileService.getProfile(user));
    }

    @PutMapping
    public ResponseEntity<ProfileResponse> updateProfile(
            Authentication auth,
            @Valid @RequestBody ProfileRequest request
    ) {
        User user = authService.getRequiredUserByEmail(auth.getName());
        return ResponseEntity.ok(profileService.updateProfile(user, request));
    }
}
