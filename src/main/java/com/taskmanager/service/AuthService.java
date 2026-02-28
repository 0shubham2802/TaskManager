package com.taskmanager.service;

import com.taskmanager.dto.request.AuthRequest;
import com.taskmanager.dto.request.CollaborationRequest;
import com.taskmanager.dto.response.ApiResponse;
import org.springframework.web.multipart.MultipartFile;

public interface AuthService {
    ApiResponse.AuthResponse login(AuthRequest.Login request);
    ApiResponse.MessageResponse register(AuthRequest.Register request);
    ApiResponse.UserProfile getMyProfile();
    ApiResponse.UserProfile updateProfile(CollaborationRequest.UpdateProfile request);
    ApiResponse.MessageResponse changePassword(AuthRequest.ChangePassword request);
    ApiResponse.MessageResponse uploadAvatar(MultipartFile file);
}
