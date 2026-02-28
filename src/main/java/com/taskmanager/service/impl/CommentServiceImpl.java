package com.taskmanager.service.impl;

import com.taskmanager.dto.request.CollaborationRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.entity.Comment;
import com.taskmanager.entity.Task;
import com.taskmanager.entity.User;
import com.taskmanager.enums.NotificationType;
import com.taskmanager.exception.AccessDeniedException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.repository.CommentRepository;
import com.taskmanager.repository.TaskRepository;
import com.taskmanager.security.SecurityUtils;
import com.taskmanager.service.CommentService;
import com.taskmanager.service.NotificationService;
import com.taskmanager.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final ProjectService projectService;
    private final NotificationService notificationService;
    private final SecurityUtils securityUtils;

    @Override
    public ApiResponse.PageResponse<ApiResponse.CommentResponse> getTaskComments(Long taskId, Pageable pageable) {
        Task task = findTask(taskId);
        requireProjectAccess(task.getProject().getId());

        Page<Comment> page = commentRepository.findByTaskIdAndParentCommentIsNull(taskId, pageable);

        return ApiResponse.PageResponse.<ApiResponse.CommentResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()))
                .page(page.getNumber()).size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages()).last(page.isLast())
                .build();
    }

    @Override
    @Transactional
    public ApiResponse.CommentResponse addComment(Long taskId, CollaborationRequest.AddComment request) {
        Task task = findTask(taskId);
        requireProjectAccess(task.getProject().getId());
        User currentUser = securityUtils.getCurrentUser();

        Comment parentComment = null;
        if (request.getParentCommentId() != null) {
            parentComment = commentRepository.findById(request.getParentCommentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent comment not found"));
        }

        Comment comment = Comment.builder()
                .content(request.getContent())
                .task(task)
                .author(currentUser)
                .parentComment(parentComment)
                .build();

        Comment saved = commentRepository.save(comment);

        // Notify task assignee and reporter about new comment
        User assignee = task.getAssignee();
        User reporter = task.getReporter();

        if (assignee != null && !assignee.getId().equals(currentUser.getId())) {
            notificationService.sendNotification(assignee, currentUser,
                    NotificationType.TASK_COMMENTED,
                    currentUser.getUsername() + " commented on: " + task.getTitle(),
                    taskId, "TASK");
        }
        if (reporter != null && !reporter.getId().equals(currentUser.getId())
                && (assignee == null || !assignee.getId().equals(reporter.getId()))) {
            notificationService.sendNotification(reporter, currentUser,
                    NotificationType.TASK_COMMENTED,
                    currentUser.getUsername() + " commented on: " + task.getTitle(),
                    taskId, "TASK");
        }

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public ApiResponse.CommentResponse updateComment(Long commentId, CollaborationRequest.UpdateComment request) {
        Comment comment = findComment(commentId);
        requireCommentOwnership(comment);

        comment.setContent(request.getContent());
        comment.setEdited(true);

        return mapToResponse(commentRepository.save(comment));
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse deleteComment(Long commentId) {
        Comment comment = findComment(commentId);
        requireCommentOwnership(comment);
        commentRepository.delete(comment);
        return ApiResponse.MessageResponse.builder().message("Comment deleted").success(true).build();
    }

    private ApiResponse.CommentResponse mapToResponse(Comment comment) {
        List<ApiResponse.CommentResponse> replies = commentRepository
                .findByParentCommentId(comment.getId())
                .stream().map(this::mapToResponse).collect(Collectors.toList());

        return ApiResponse.CommentResponse.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .edited(comment.isEdited())
                .author(mapUserSummary(comment.getAuthor()))
                .parentCommentId(comment.getParentComment() != null ? comment.getParentComment().getId() : null)
                .replies(replies)
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }

    private ApiResponse.UserSummary mapUserSummary(User user) {
        return ApiResponse.UserSummary.builder()
                .id(user.getId()).username(user.getUsername())
                .email(user.getEmail()).firstName(user.getFirstName())
                .lastName(user.getLastName()).avatarUrl(user.getAvatarUrl())
                .build();
    }

    private Task findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    private Comment findComment(Long id) {
        return commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", id));
    }

    private void requireProjectAccess(Long projectId) {
        if (!projectService.isProjectMember(projectId, securityUtils.getCurrentUserId())) {
            throw new AccessDeniedException();
        }
    }

    private void requireCommentOwnership(Comment comment) {
        if (!comment.getAuthor().getId().equals(securityUtils.getCurrentUserId())) {
            throw new AccessDeniedException("You can only edit your own comments");
        }
    }
}
