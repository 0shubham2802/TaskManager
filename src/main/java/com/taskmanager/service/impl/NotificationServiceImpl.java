package com.taskmanager.service.impl;

import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.entity.Notification;
import com.taskmanager.entity.User;
import com.taskmanager.enums.NotificationType;
import com.taskmanager.exception.AccessDeniedException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.repository.NotificationRepository;
import com.taskmanager.security.SecurityUtils;
import com.taskmanager.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final SecurityUtils securityUtils;
    private final SimpMessagingTemplate messagingTemplate; // WebSocket

    @Override
    public ApiResponse.PageResponse<ApiResponse.NotificationResponse> getMyNotifications(Pageable pageable) {
        Long userId = securityUtils.getCurrentUserId();
        Page<Notification> page = notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(userId, pageable);

        return ApiResponse.PageResponse.<ApiResponse.NotificationResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()))
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages()).last(page.isLast())
                .build();
    }

    @Override
    public long getUnreadCount() {
        return notificationRepository.countByRecipientIdAndReadFalse(securityUtils.getCurrentUserId());
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));

        if (!notification.getRecipient().getId().equals(securityUtils.getCurrentUserId())) {
            throw new AccessDeniedException();
        }

        notification.setRead(true);
        notification.setReadAt(LocalDateTime.now());
        notificationRepository.save(notification);

        return ApiResponse.MessageResponse.builder().message("Notification marked as read").success(true).build();
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse markAllAsRead() {
        notificationRepository.markAllAsRead(securityUtils.getCurrentUserId());
        return ApiResponse.MessageResponse.builder().message("All notifications marked as read").success(true).build();
    }

    @Override
    @Transactional
    public void sendNotification(User recipient, User actor, NotificationType type,
                                 String message, Long resourceId, String resourceType) {
        Notification notification = Notification.builder()
                .recipient(recipient)
                .actor(actor)
                .type(type)
                .message(message)
                .resourceId(resourceId)
                .resourceType(resourceType)
                .build();

        Notification saved = notificationRepository.save(notification);

        // Push via WebSocket to user's personal queue
        try {
            ApiResponse.NotificationResponse notificationResponse = mapToResponse(saved);
            messagingTemplate.convertAndSendToUser(
                    recipient.getUsername(),
                    "/queue/notifications",
                    notificationResponse
            );
        } catch (Exception e) {
            log.warn("Could not push WebSocket notification to {}: {}", recipient.getUsername(), e.getMessage());
        }
    }

    private ApiResponse.NotificationResponse mapToResponse(Notification n) {
        return ApiResponse.NotificationResponse.builder()
                .id(n.getId())
                .type(n.getType())
                .message(n.getMessage())
                .read(n.isRead())
                .readAt(n.getReadAt())
                .resourceId(n.getResourceId())
                .resourceType(n.getResourceType())
                .actor(n.getActor() != null ? ApiResponse.UserSummary.builder()
                        .id(n.getActor().getId())
                        .username(n.getActor().getUsername())
                        .avatarUrl(n.getActor().getAvatarUrl())
                        .build() : null)
                .createdAt(n.getCreatedAt())
                .build();
    }
}
