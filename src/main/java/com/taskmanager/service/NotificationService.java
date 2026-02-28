package com.taskmanager.service;

import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.entity.User;
import com.taskmanager.enums.NotificationType;
import org.springframework.data.domain.Pageable;

public interface NotificationService {
    ApiResponse.PageResponse<ApiResponse.NotificationResponse> getMyNotifications(Pageable pageable);
    long getUnreadCount();
    ApiResponse.MessageResponse markAsRead(Long notificationId);
    ApiResponse.MessageResponse markAllAsRead();

    // Internal - called by other services
    void sendNotification(User recipient, User actor, NotificationType type, String message, Long resourceId, String resourceType);
}
