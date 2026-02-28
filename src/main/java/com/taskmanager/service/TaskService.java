package com.taskmanager.service;

import com.taskmanager.dto.request.TaskRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.enums.TaskPriority;
import com.taskmanager.enums.TaskStatus;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TaskService {
    ApiResponse.PageResponse<ApiResponse.TaskResponse> getProjectTasks(Long projectId, TaskStatus status,
            TaskPriority priority, Long assigneeId, String search, Pageable pageable);

    ApiResponse.TaskResponse getTaskById(Long taskId);
    ApiResponse.TaskResponse createTask(Long projectId, TaskRequest request);
    ApiResponse.TaskResponse updateTask(Long taskId, TaskRequest request);
    ApiResponse.MessageResponse deleteTask(Long taskId);
    ApiResponse.TaskResponse updateTaskStatus(Long taskId, TaskStatus status);
    ApiResponse.TaskResponse assignTask(Long taskId, Long assigneeId);

    ApiResponse.PageResponse<ApiResponse.TaskResponse> getMyTasks(TaskStatus status, Pageable pageable);
    List<ApiResponse.TaskSummary> getOverdueTasks();
    List<ApiResponse.TaskSummary> getDueSoonTasks(int days);
    List<ApiResponse.TaskResponse> getSubtasks(Long parentTaskId);
}
