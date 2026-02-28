package com.taskmanager.service.impl;

import com.taskmanager.dto.request.TaskRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.entity.Project;
import com.taskmanager.entity.Task;
import com.taskmanager.entity.User;
import com.taskmanager.enums.NotificationType;
import com.taskmanager.enums.TaskPriority;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.exception.AccessDeniedException;
import com.taskmanager.exception.BadRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.repository.AttachmentRepository;
import com.taskmanager.repository.CommentRepository;
import com.taskmanager.repository.ProjectRepository;
import com.taskmanager.repository.TaskRepository;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.security.SecurityUtils;
import com.taskmanager.service.NotificationService;
import com.taskmanager.service.ProjectService;
import com.taskmanager.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;
    private final AttachmentRepository attachmentRepository;
    private final ProjectService projectService;
    private final NotificationService notificationService;
    private final SecurityUtils securityUtils;

    @Override
    public ApiResponse.PageResponse<ApiResponse.TaskResponse> getProjectTasks(Long projectId, TaskStatus status,
            TaskPriority priority, Long assigneeId, String search, Pageable pageable) {

        requireProjectAccess(projectId);

        Page<Task> page;
        if (search != null && !search.isBlank()) {
            page = taskRepository.searchInProject(projectId, search, pageable);
        } else if (status != null) {
            page = taskRepository.findByProjectIdAndStatus(projectId, status, pageable);
        } else if (priority != null) {
            page = taskRepository.findByProjectIdAndPriority(projectId, priority, pageable);
        } else if (assigneeId != null) {
            page = taskRepository.findByProjectIdAndAssigneeId(projectId, assigneeId, pageable);
        } else {
            page = taskRepository.findByProjectId(projectId, pageable);
        }

        return toPageResponse(page);
    }

    @Override
    public ApiResponse.TaskResponse getTaskById(Long taskId) {
        Task task = findTask(taskId);
        requireProjectAccess(task.getProject().getId());
        return mapToResponse(task);
    }

    @Override
    @Transactional
    public ApiResponse.TaskResponse createTask(Long projectId, TaskRequest request) {
        requireProjectAccess(projectId);
        User currentUser = securityUtils.getCurrentUser();

        Project project = projectRepository.findByIdAndArchivedFalse(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));

        User assignee = null;
        if (request.getAssigneeId() != null) {
            assignee = userRepository.findById(request.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Assignee user not found"));
            if (!projectService.isProjectMember(projectId, assignee.getId())) {
                throw new BadRequestException("Assignee must be a project member");
            }
        }

        Task parentTask = null;
        if (request.getParentTaskId() != null) {
            parentTask = findTask(request.getParentTaskId());
        }

        Task task = Task.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .status(request.getStatus() != null ? request.getStatus() : TaskStatus.TODO)
                .priority(request.getPriority() != null ? request.getPriority() : TaskPriority.MEDIUM)
                .dueDate(request.getDueDate())
                .estimatedHours(request.getEstimatedHours())
                .tags(request.getTags())
                .project(project)
                .reporter(currentUser)
                .assignee(assignee)
                .parentTask(parentTask)
                .build();

        Task saved = taskRepository.save(task);

        // Notify assignee
        if (assignee != null && !assignee.getId().equals(currentUser.getId())) {
            notificationService.sendNotification(assignee, currentUser,
                    NotificationType.TASK_ASSIGNED,
                    "You have been assigned to task: " + saved.getTitle(),
                    saved.getId(), "TASK");
        }

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public ApiResponse.TaskResponse updateTask(Long taskId, TaskRequest request) {
        Task task = findTask(taskId);
        requireProjectAccess(task.getProject().getId());

        if (request.getTitle() != null) task.setTitle(request.getTitle());
        if (request.getDescription() != null) task.setDescription(request.getDescription());
        if (request.getStatus() != null) task.setStatus(request.getStatus());
        if (request.getPriority() != null) task.setPriority(request.getPriority());
        if (request.getDueDate() != null) task.setDueDate(request.getDueDate());
        if (request.getEstimatedHours() != null) task.setEstimatedHours(request.getEstimatedHours());
        if (request.getTags() != null) task.setTags(request.getTags());

        if (request.getAssigneeId() != null) {
            User assignee = userRepository.findById(request.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Assignee not found"));
            task.setAssignee(assignee);
        }

        Task saved = taskRepository.save(task);

        // Notify about update
        if (task.getAssignee() != null) {
            notificationService.sendNotification(task.getAssignee(), securityUtils.getCurrentUser(),
                    NotificationType.TASK_UPDATED,
                    "Task updated: " + saved.getTitle(),
                    saved.getId(), "TASK");
        }

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse deleteTask(Long taskId) {
        Task task = findTask(taskId);
        requireProjectAccess(task.getProject().getId());
        taskRepository.delete(task);
        return ApiResponse.MessageResponse.builder().message("Task deleted successfully").success(true).build();
    }

    @Override
    @Transactional
    public ApiResponse.TaskResponse updateTaskStatus(Long taskId, TaskStatus status) {
        Task task = findTask(taskId);
        requireProjectAccess(task.getProject().getId());
        task.setStatus(status);
        return mapToResponse(taskRepository.save(task));
    }

    @Override
    @Transactional
    public ApiResponse.TaskResponse assignTask(Long taskId, Long assigneeId) {
        Task task = findTask(taskId);
        requireProjectAccess(task.getProject().getId());

        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!projectService.isProjectMember(task.getProject().getId(), assigneeId)) {
            throw new BadRequestException("Assignee must be a project member");
        }

        task.setAssignee(assignee);
        Task saved = taskRepository.save(task);

        notificationService.sendNotification(assignee, securityUtils.getCurrentUser(),
                NotificationType.TASK_ASSIGNED,
                "You have been assigned to: " + saved.getTitle(),
                saved.getId(), "TASK");

        return mapToResponse(saved);
    }

    @Override
    public ApiResponse.PageResponse<ApiResponse.TaskResponse> getMyTasks(TaskStatus status, Pageable pageable) {
        Long userId = securityUtils.getCurrentUserId();
        Page<Task> page = status != null
                ? taskRepository.findByProjectIdAndAssigneeId(null, userId, pageable)
                : taskRepository.findByAssigneeId(userId, pageable);
        return toPageResponse(page);
    }

    @Override
    public List<ApiResponse.TaskSummary> getOverdueTasks() {
        Long userId = securityUtils.getCurrentUserId();
        return taskRepository.findOverdueTasks(userId, LocalDate.now())
                .stream().map(this::mapToSummary).collect(Collectors.toList());
    }

    @Override
    public List<ApiResponse.TaskSummary> getDueSoonTasks(int days) {
        Long userId = securityUtils.getCurrentUserId();
        return taskRepository.findDueSoonTasks(userId, LocalDate.now(), LocalDate.now().plusDays(days))
                .stream().map(this::mapToSummary).collect(Collectors.toList());
    }

    @Override
    public List<ApiResponse.TaskResponse> getSubtasks(Long parentTaskId) {
        return taskRepository.findByParentTaskId(parentTaskId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    // ─── Helpers ────────────────────────────────────────────────────

    private Task findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    private void requireProjectAccess(Long projectId) {
        Long userId = securityUtils.getCurrentUserId();
        if (!projectService.isProjectMember(projectId, userId)) {
            throw new AccessDeniedException("You do not have access to this project");
        }
    }

    private ApiResponse.TaskResponse mapToResponse(Task task) {
        return ApiResponse.TaskResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .priority(task.getPriority())
                .dueDate(task.getDueDate())
                .completedAt(task.getCompletedAt())
                .estimatedHours(task.getEstimatedHours())
                .actualHours(task.getActualHours())
                .tags(task.getTags())
                .reporter(task.getReporter() != null ? mapUserSummary(task.getReporter()) : null)
                .assignee(task.getAssignee() != null ? mapUserSummary(task.getAssignee()) : null)
                .projectId(task.getProject().getId())
                .projectName(task.getProject().getName())
                .parentTaskId(task.getParentTask() != null ? task.getParentTask().getId() : null)
                .subtaskCount(task.getSubtasks().size())
                .commentCount((int) commentRepository.countByTaskId(task.getId()))
                .attachmentCount((int) attachmentRepository.countByTaskId(task.getId()))
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }

    private ApiResponse.TaskSummary mapToSummary(Task task) {
        return ApiResponse.TaskSummary.builder()
                .id(task.getId()).title(task.getTitle())
                .status(task.getStatus()).priority(task.getPriority())
                .dueDate(task.getDueDate())
                .assignee(task.getAssignee() != null ? mapUserSummary(task.getAssignee()) : null)
                .build();
    }

    private ApiResponse.UserSummary mapUserSummary(User user) {
        return ApiResponse.UserSummary.builder()
                .id(user.getId()).username(user.getUsername())
                .email(user.getEmail()).firstName(user.getFirstName())
                .lastName(user.getLastName()).avatarUrl(user.getAvatarUrl())
                .build();
    }

    private ApiResponse.PageResponse<ApiResponse.TaskResponse> toPageResponse(Page<Task> page) {
        return ApiResponse.PageResponse.<ApiResponse.TaskResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()))
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }
}
