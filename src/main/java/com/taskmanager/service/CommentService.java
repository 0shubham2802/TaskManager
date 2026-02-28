package com.taskmanager.service;

import com.taskmanager.dto.request.CollaborationRequest;
import com.taskmanager.dto.response.ApiResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CommentService {
    ApiResponse.PageResponse<ApiResponse.CommentResponse> getTaskComments(Long taskId, Pageable pageable);
    ApiResponse.CommentResponse addComment(Long taskId, CollaborationRequest.AddComment request);
    ApiResponse.CommentResponse updateComment(Long commentId, CollaborationRequest.UpdateComment request);
    ApiResponse.MessageResponse deleteComment(Long commentId);
}
