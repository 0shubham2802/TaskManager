package com.taskmanager.service.impl;

import com.taskmanager.dto.request.AuthRequest;
import com.taskmanager.dto.request.CollaborationRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.entity.User;
import com.taskmanager.exception.BadRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.repository.TaskRepository;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.security.JwtTokenProvider;
import com.taskmanager.security.SecurityUtils;
import com.taskmanager.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final SecurityUtils securityUtils;
    private final TaskRepository taskRepository;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Override
    public ApiResponse.AuthResponse login(AuthRequest.Login request) {
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsernameOrEmail(), request.getPassword())
        );

        String token = jwtTokenProvider.generateToken(auth);
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();

        return ApiResponse.AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getExpirationMs())
                .user(mapToUserSummary(user))
                .build();
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse register(AuthRequest.Register request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("Username '" + request.getUsername() + "' is already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email '" + request.getEmail() + "' is already registered");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .roles(Set.of("ROLE_USER"))
                .build();

        userRepository.save(user);
        return ApiResponse.MessageResponse.builder().message("User registered successfully").success(true).build();
    }

    @Override
    public ApiResponse.UserProfile getMyProfile() {
        User user = securityUtils.getCurrentUser();
        return buildUserProfile(user);
    }

    @Override
    @Transactional
    public ApiResponse.UserProfile updateProfile(CollaborationRequest.UpdateProfile request) {
        User user = securityUtils.getCurrentUser();

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getBio() != null) user.setBio(request.getBio());

        return buildUserProfile(userRepository.save(user));
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse changePassword(AuthRequest.ChangePassword request) {
        User user = securityUtils.getCurrentUser();

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        return ApiResponse.MessageResponse.builder().message("Password changed successfully").success(true).build();
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse uploadAvatar(MultipartFile file) {
        User user = securityUtils.getCurrentUser();

        if (file.isEmpty()) throw new BadRequestException("File is empty");
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BadRequestException("Only image files are allowed for avatar");
        }

        try {
            Path dir = Paths.get(uploadDir, "avatars");
            Files.createDirectories(dir);
            String fileName = "avatar_" + user.getId() + "_" + UUID.randomUUID() + getExtension(file.getOriginalFilename());
            Path filePath = dir.resolve(fileName);
            Files.write(filePath, file.getBytes());

            user.setAvatarUrl("/api/files/avatars/" + fileName);
            userRepository.save(user);

            return ApiResponse.MessageResponse.builder().message("Avatar uploaded successfully").success(true).build();
        } catch (IOException e) {
            throw new BadRequestException("Failed to upload avatar: " + e.getMessage());
        }
    }

    private ApiResponse.UserProfile buildUserProfile(User user) {
        return ApiResponse.UserProfile.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .avatarUrl(user.getAvatarUrl())
                .bio(user.getBio())
                .createdAt(user.getCreatedAt())
                .totalProjects(user.getOwnedProjects().size())
                .build();
    }

    private ApiResponse.UserSummary mapToUserSummary(User user) {
        return ApiResponse.UserSummary.builder()
                .id(user.getId()).username(user.getUsername())
                .email(user.getEmail()).firstName(user.getFirstName())
                .lastName(user.getLastName()).avatarUrl(user.getAvatarUrl())
                .build();
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return ".jpg";
        return filename.substring(filename.lastIndexOf('.'));
    }
}
