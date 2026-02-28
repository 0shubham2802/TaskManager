package com.taskmanager.controller;

import com.taskmanager.dto.request.TaskRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.enums.TaskPriority;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    // ─── Project Task Endpoints ──────────────────────────────────────

    @GetMapping("/api/projects/{projectId}/tasks")
    public ResponseEntity<ApiResponse.PageResponse<ApiResponse.TaskResponse>> getProjectTasks(
            @PathVariable Long projectId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        return ResponseEntity.ok(taskService.getProjectTasks(
                projectId, status, priority, assigneeId, search,
                PageRequest.of(page, size, sort)));
    }

    @PostMapping("/api/projects/{projectId}/tasks")
    public ResponseEntity<ApiResponse.TaskResponse> createTask(
            @PathVariable Long projectId,
            @Valid @RequestBody TaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createTask(projectId, request));
    }

    // ─── Individual Task Endpoints ───────────────────────────────────

    @GetMapping("/api/tasks/{taskId}")
    public ResponseEntity<ApiResponse.TaskResponse> getTask(@PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getTaskById(taskId));
    }

    @PutMapping("/api/tasks/{taskId}")
    public ResponseEntity<ApiResponse.TaskResponse> updateTask(
            @PathVariable Long taskId,
            @Valid @RequestBody TaskRequest request) {
        return ResponseEntity.ok(taskService.updateTask(taskId, request));
    }

    @DeleteMapping("/api/tasks/{taskId}")
    public ResponseEntity<ApiResponse.MessageResponse> deleteTask(@PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.deleteTask(taskId));
    }

    @PatchMapping("/api/tasks/{taskId}/status")
    public ResponseEntity<ApiResponse.TaskResponse> updateStatus(
            @PathVariable Long taskId,
            @RequestParam TaskStatus status) {
        return ResponseEntity.ok(taskService.updateTaskStatus(taskId, status));
    }

    @PatchMapping("/api/tasks/{taskId}/assign")
    public ResponseEntity<ApiResponse.TaskResponse> assignTask(
            @PathVariable Long taskId,
            @RequestParam Long assigneeId) {
        return ResponseEntity.ok(taskService.assignTask(taskId, assigneeId));
    }

    @GetMapping("/api/tasks/{taskId}/subtasks")
    public ResponseEntity<List<ApiResponse.TaskResponse>> getSubtasks(@PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getSubtasks(taskId));
    }

    // ─── My Tasks Dashboard Endpoints ───────────────────────────────

    @GetMapping("/api/tasks/my")
    public ResponseEntity<ApiResponse.PageResponse<ApiResponse.TaskResponse>> getMyTasks(
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(taskService.getMyTasks(status, PageRequest.of(page, size)));
    }

    @GetMapping("/api/tasks/overdue")
    public ResponseEntity<List<ApiResponse.TaskSummary>> getOverdueTasks() {
        return ResponseEntity.ok(taskService.getOverdueTasks());
    }

    @GetMapping("/api/tasks/due-soon")
    public ResponseEntity<List<ApiResponse.TaskSummary>> getDueSoonTasks(
            @RequestParam(defaultValue = "7") int days) {
        return ResponseEntity.ok(taskService.getDueSoonTasks(days));
    }
}
