package com.taskmanager.service.impl;

import com.taskmanager.dto.request.CollaborationRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.entity.Project;
import com.taskmanager.entity.ProjectMember;
import com.taskmanager.entity.User;
import com.taskmanager.enums.NotificationType;
import com.taskmanager.enums.ProjectRole;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.exception.AccessDeniedException;
import com.taskmanager.exception.BadRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.repository.ProjectMemberRepository;
import com.taskmanager.repository.ProjectRepository;
import com.taskmanager.repository.TaskRepository;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.security.SecurityUtils;
import com.taskmanager.service.NotificationService;
import com.taskmanager.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final NotificationService notificationService;
    private final SecurityUtils securityUtils;

    @Override
    public List<ApiResponse.ProjectResponse> getMyProjects() {
        Long userId = securityUtils.getCurrentUserId();
        return projectRepository.findAllProjectsForUser(userId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    public ApiResponse.ProjectResponse getProjectById(Long projectId) {
        requireMembership(projectId);
        Project project = findProject(projectId);
        return mapToResponse(project);
    }

    @Override
    @Transactional
    public ApiResponse.ProjectResponse createProject(CollaborationRequest.CreateProject request) {
        User currentUser = securityUtils.getCurrentUser();

        Project project = Project.builder()
                .name(request.getName())
                .description(request.getDescription())
                .color(request.getColor())
                .owner(currentUser)
                .build();

        Project saved = projectRepository.save(project);

        // Auto-add owner as OWNER member
        ProjectMember ownerMember = ProjectMember.builder()
                .project(saved)
                .user(currentUser)
                .role(ProjectRole.OWNER)
                .build();
        memberRepository.save(ownerMember);

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public ApiResponse.ProjectResponse updateProject(Long projectId, CollaborationRequest.UpdateProject request) {
        requireRole(projectId, ProjectRole.ADMIN);
        Project project = findProject(projectId);

        if (request.getName() != null) project.setName(request.getName());
        if (request.getDescription() != null) project.setDescription(request.getDescription());
        if (request.getColor() != null) project.setColor(request.getColor());

        return mapToResponse(projectRepository.save(project));
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse archiveProject(Long projectId) {
        requireRole(projectId, ProjectRole.OWNER);
        Project project = findProject(projectId);
        project.setArchived(true);
        projectRepository.save(project);
        return success("Project archived successfully");
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse deleteProject(Long projectId) {
        requireRole(projectId, ProjectRole.OWNER);
        projectRepository.deleteById(projectId);
        return success("Project deleted successfully");
    }

    @Override
    public List<ApiResponse.ProjectMemberResponse> getProjectMembers(Long projectId) {
        requireMembership(projectId);
        return findProject(projectId).getMembers()
                .stream().map(this::mapMemberToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse inviteMember(Long projectId, CollaborationRequest.InviteMember request) {
        requireRole(projectId, ProjectRole.ADMIN);
        Project project = findProject(projectId);

        User invitedUser = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + request.getEmail()));

        if (memberRepository.existsByProjectIdAndUserId(projectId, invitedUser.getId())) {
            throw new BadRequestException("User is already a member of this project");
        }

        ProjectMember member = ProjectMember.builder()
                .project(project)
                .user(invitedUser)
                .role(request.getRole())
                .build();
        memberRepository.save(member);

        // Send notification
        notificationService.sendNotification(invitedUser, securityUtils.getCurrentUser(),
                NotificationType.PROJECT_INVITE,
                "You have been invited to project: " + project.getName(),
                projectId, "PROJECT");

        return success("Member invited successfully");
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse updateMemberRole(Long projectId, Long userId, CollaborationRequest.UpdateMemberRole request) {
        requireRole(projectId, ProjectRole.OWNER);
        ProjectMember member = memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));

        if (member.getRole() == ProjectRole.OWNER) {
            throw new BadRequestException("Cannot change the role of the project owner");
        }

        member.setRole(request.getRole());
        memberRepository.save(member);
        return success("Member role updated successfully");
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse removeMember(Long projectId, Long userId) {
        requireRole(projectId, ProjectRole.ADMIN);
        Long currentUserId = securityUtils.getCurrentUserId();

        if (userId.equals(currentUserId)) {
            throw new BadRequestException("Use 'leave project' to remove yourself");
        }

        ProjectMember member = memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));

        if (member.getRole() == ProjectRole.OWNER) {
            throw new BadRequestException("Cannot remove the project owner");
        }

        memberRepository.deleteByProjectIdAndUserId(projectId, userId);
        return success("Member removed successfully");
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse leaveProject(Long projectId) {
        Long currentUserId = securityUtils.getCurrentUserId();
        ProjectMember member = memberRepository.findByProjectIdAndUserId(projectId, currentUserId)
                .orElseThrow(() -> new BadRequestException("You are not a member of this project"));

        if (member.getRole() == ProjectRole.OWNER) {
            throw new BadRequestException("Owners cannot leave a project. Transfer ownership or delete the project.");
        }

        memberRepository.deleteByProjectIdAndUserId(projectId, currentUserId);
        return success("You have left the project");
    }

    @Override
    public ApiResponse.ProjectStats getProjectStats(Long projectId) {
        requireMembership(projectId);
        Project project = findProject(projectId);

        return ApiResponse.ProjectStats.builder()
                .totalTasks(taskRepository.count())
                .todoTasks(taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.TODO))
                .inProgressTasks(taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.IN_PROGRESS))
                .inReviewTasks(taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.IN_REVIEW))
                .doneTasks(taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.DONE))
                .blockedTasks(taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.BLOCKED))
                .memberCount(project.getMembers().size())
                .build();
    }

    @Override
    public boolean isProjectMember(Long projectId, Long userId) {
        return memberRepository.existsByProjectIdAndUserId(projectId, userId);
    }

    @Override
    public ProjectRole getMemberRole(Long projectId, Long userId) {
        return memberRepository.findByProjectIdAndUserId(projectId, userId)
                .map(ProjectMember::getRole)
                .orElseThrow(AccessDeniedException::new);
    }

    // ─── Private Helpers ─────────────────────────────────────────────

    private Project findProject(Long id) {
        return projectRepository.findByIdAndArchivedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", id));
    }

    private void requireMembership(Long projectId) {
        Long userId = securityUtils.getCurrentUserId();
        if (!isProjectMember(projectId, userId)) {
            throw new AccessDeniedException("You are not a member of this project");
        }
    }

    private void requireRole(Long projectId, ProjectRole minimumRole) {
        Long userId = securityUtils.getCurrentUserId();
        ProjectRole role = getMemberRole(projectId, userId);
        if (!hasRequiredRole(role, minimumRole)) {
            throw new AccessDeniedException("Insufficient permissions for this action");
        }
    }

    private boolean hasRequiredRole(ProjectRole actual, ProjectRole required) {
        int[] hierarchy = {0, 0, 0, 0};
        // VIEWER < MEMBER < ADMIN < OWNER
        return switch (required) {
            case VIEWER -> true;
            case MEMBER -> actual == ProjectRole.MEMBER || actual == ProjectRole.ADMIN || actual == ProjectRole.OWNER;
            case ADMIN -> actual == ProjectRole.ADMIN || actual == ProjectRole.OWNER;
            case OWNER -> actual == ProjectRole.OWNER;
        };
    }

    private ApiResponse.ProjectResponse mapToResponse(Project project) {
        long doneCount = taskRepository.countByProjectIdAndStatus(project.getId(), TaskStatus.DONE);

        return ApiResponse.ProjectResponse.builder()
                .id(project.getId())
                .name(project.getName())
                .description(project.getDescription())
                .color(project.getColor())
                .archived(project.isArchived())
                .owner(mapUserSummary(project.getOwner()))
                .memberCount(project.getMembers().size())
                .taskCount(project.getTasks().size())
                .completedTaskCount((int) doneCount)
                .createdAt(project.getCreatedAt())
                .updatedAt(project.getUpdatedAt())
                .build();
    }

    private ApiResponse.ProjectMemberResponse mapMemberToResponse(ProjectMember member) {
        return ApiResponse.ProjectMemberResponse.builder()
                .id(member.getId())
                .user(mapUserSummary(member.getUser()))
                .role(member.getRole())
                .joinedAt(member.getCreatedAt())
                .build();
    }

    private ApiResponse.UserSummary mapUserSummary(User user) {
        return ApiResponse.UserSummary.builder()
                .id(user.getId()).username(user.getUsername())
                .email(user.getEmail()).firstName(user.getFirstName())
                .lastName(user.getLastName()).avatarUrl(user.getAvatarUrl())
                .build();
    }

    private ApiResponse.MessageResponse success(String message) {
        return ApiResponse.MessageResponse.builder().message(message).success(true).build();
    }
}
