package com.taskmanager.controller;

import com.taskmanager.dto.request.CollaborationRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    // ─── Projects CRUD ──────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<List<ApiResponse.ProjectResponse>> getMyProjects() {
        return ResponseEntity.ok(projectService.getMyProjects());
    }

    @GetMapping("/{projectId}")
    public ResponseEntity<ApiResponse.ProjectResponse> getProject(@PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.getProjectById(projectId));
    }

    @PostMapping
    public ResponseEntity<ApiResponse.ProjectResponse> createProject(
            @Valid @RequestBody CollaborationRequest.CreateProject request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.createProject(request));
    }

    @PutMapping("/{projectId}")
    public ResponseEntity<ApiResponse.ProjectResponse> updateProject(
            @PathVariable Long projectId,
            @Valid @RequestBody CollaborationRequest.UpdateProject request) {
        return ResponseEntity.ok(projectService.updateProject(projectId, request));
    }

    @PatchMapping("/{projectId}/archive")
    public ResponseEntity<ApiResponse.MessageResponse> archiveProject(@PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.archiveProject(projectId));
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<ApiResponse.MessageResponse> deleteProject(@PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.deleteProject(projectId));
    }

    @GetMapping("/{projectId}/stats")
    public ResponseEntity<ApiResponse.ProjectStats> getProjectStats(@PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.getProjectStats(projectId));
    }

    // ─── Members ────────────────────────────────────────────────────

    @GetMapping("/{projectId}/members")
    public ResponseEntity<List<ApiResponse.ProjectMemberResponse>> getMembers(@PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.getProjectMembers(projectId));
    }

    @PostMapping("/{projectId}/members")
    public ResponseEntity<ApiResponse.MessageResponse> inviteMember(
            @PathVariable Long projectId,
            @Valid @RequestBody CollaborationRequest.InviteMember request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.inviteMember(projectId, request));
    }

    @PatchMapping("/{projectId}/members/{userId}/role")
    public ResponseEntity<ApiResponse.MessageResponse> updateMemberRole(
            @PathVariable Long projectId,
            @PathVariable Long userId,
            @Valid @RequestBody CollaborationRequest.UpdateMemberRole request) {
        return ResponseEntity.ok(projectService.updateMemberRole(projectId, userId, request));
    }

    @DeleteMapping("/{projectId}/members/{userId}")
    public ResponseEntity<ApiResponse.MessageResponse> removeMember(
            @PathVariable Long projectId,
            @PathVariable Long userId) {
        return ResponseEntity.ok(projectService.removeMember(projectId, userId));
    }

    @PostMapping("/{projectId}/leave")
    public ResponseEntity<ApiResponse.MessageResponse> leaveProject(@PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.leaveProject(projectId));
    }
}
