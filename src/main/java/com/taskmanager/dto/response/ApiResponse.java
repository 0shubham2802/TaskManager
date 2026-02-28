package com.taskmanager.dto.response;

import com.taskmanager.enums.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public class ApiResponse {

    // ─── Auth ───────────────────────────────────────────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class AuthResponse {
        private String accessToken;
        @Builder.Default
        private String tokenType = "Bearer";
        private Long expiresIn;
        private UserSummary user;
    }

    // ─── Users ──────────────────────────────────────────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class UserSummary {
        private Long id;
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private String avatarUrl;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class UserProfile {
        private Long id;
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private String avatarUrl;
        private String bio;
        private LocalDateTime createdAt;
        private int totalProjects;
        private int totalTasksAssigned;
        private int totalTasksCompleted;
    }

    // ─── Projects ───────────────────────────────────────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ProjectResponse {
        private Long id;
        private String name;
        private String description;
        private String color;
        private boolean archived;
        private UserSummary owner;
        private int memberCount;
        private int taskCount;
        private int completedTaskCount;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ProjectMemberResponse {
        private Long id;
        private UserSummary user;
        private ProjectRole role;
        private LocalDateTime joinedAt;
    }

    // ─── Tasks ──────────────────────────────────────────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TaskResponse {
        private Long id;
        private String title;
        private String description;
        private TaskStatus status;
        private TaskPriority priority;
        private LocalDate dueDate;
        private LocalDateTime completedAt;
        private Double estimatedHours;
        private Double actualHours;
        private Set<String> tags;
        private UserSummary reporter;
        private UserSummary assignee;
        private Long projectId;
        private String projectName;
        private Long parentTaskId;
        private int subtaskCount;
        private int commentCount;
        private int attachmentCount;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TaskSummary {
        private Long id;
        private String title;
        private TaskStatus status;
        private TaskPriority priority;
        private LocalDate dueDate;
        private UserSummary assignee;
    }

    // ─── Comments ───────────────────────────────────────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CommentResponse {
        private Long id;
        private String content;
        private boolean edited;
        private UserSummary author;
        private Long parentCommentId;
        private List<CommentResponse> replies;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    // ─── Attachments ────────────────────────────────────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class AttachmentResponse {
        private Long id;
        private String fileName;
        private String originalFileName;
        private String contentType;
        private Long fileSize;
        private String downloadUrl;
        private UserSummary uploader;
        private LocalDateTime uploadedAt;
    }

    // ─── Notifications ──────────────────────────────────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class NotificationResponse {
        private Long id;
        private NotificationType type;
        private String message;
        private boolean read;
        private LocalDateTime readAt;
        private Long resourceId;
        private String resourceType;
        private UserSummary actor;
        private LocalDateTime createdAt;
    }

    // ─── Generic ────────────────────────────────────────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class MessageResponse {
        private String message;
        private boolean success;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class PageResponse<T> {
        private List<T> content;
        private int page;
        private int size;
        private long totalElements;
        private int totalPages;
        private boolean last;
    }

    // ─── Dashboard / Stats ───────────────────────────────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ProjectStats {
        private long totalTasks;
        private long todoTasks;
        private long inProgressTasks;
        private long inReviewTasks;
        private long doneTasks;
        private long blockedTasks;
        private long overdueTasks;
        private int memberCount;
    }
}
