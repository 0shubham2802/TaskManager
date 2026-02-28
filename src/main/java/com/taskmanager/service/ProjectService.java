package com.taskmanager.service;

import com.taskmanager.dto.request.CollaborationRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.enums.ProjectRole;

import java.util.List;

public interface ProjectService {
    List<ApiResponse.ProjectResponse> getMyProjects();
    ApiResponse.ProjectResponse getProjectById(Long projectId);
    ApiResponse.ProjectResponse createProject(CollaborationRequest.CreateProject request);
    ApiResponse.ProjectResponse updateProject(Long projectId, CollaborationRequest.UpdateProject request);
    ApiResponse.MessageResponse archiveProject(Long projectId);
    ApiResponse.MessageResponse deleteProject(Long projectId);

    // Members
    List<ApiResponse.ProjectMemberResponse> getProjectMembers(Long projectId);
    ApiResponse.MessageResponse inviteMember(Long projectId, CollaborationRequest.InviteMember request);
    ApiResponse.MessageResponse updateMemberRole(Long projectId, Long userId, CollaborationRequest.UpdateMemberRole request);
    ApiResponse.MessageResponse removeMember(Long projectId, Long userId);
    ApiResponse.MessageResponse leaveProject(Long projectId);

    // Stats
    ApiResponse.ProjectStats getProjectStats(Long projectId);

    // Access control
    boolean isProjectMember(Long projectId, Long userId);
    ProjectRole getMemberRole(Long projectId, Long userId);
}
