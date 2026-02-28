package com.taskmanager.controller;

import com.taskmanager.dto.request.AuthRequest;
import com.taskmanager.dto.request.CollaborationRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse.MessageResponse> register(@Valid @RequestBody AuthRequest.Register request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse.AuthResponse> login(@Valid @RequestBody AuthRequest.Login request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse.UserProfile> getProfile() {
        return ResponseEntity.ok(authService.getMyProfile());
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse.UserProfile> updateProfile(
            @Valid @RequestBody CollaborationRequest.UpdateProfile request) {
        return ResponseEntity.ok(authService.updateProfile(request));
    }

    @PutMapping("/me/password")
    public ResponseEntity<ApiResponse.MessageResponse> changePassword(
            @Valid @RequestBody AuthRequest.ChangePassword request) {
        return ResponseEntity.ok(authService.changePassword(request));
    }

    @PostMapping("/me/avatar")
    public ResponseEntity<ApiResponse.MessageResponse> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(authService.uploadAvatar(file));
    }
}
