package com.taskmanager.service;

import com.taskmanager.dto.response.ApiResponse;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AttachmentService {
    List<ApiResponse.AttachmentResponse> getTaskAttachments(Long taskId);
    ApiResponse.AttachmentResponse uploadAttachment(Long taskId, MultipartFile file);
    Resource downloadAttachment(Long attachmentId);
    ApiResponse.MessageResponse deleteAttachment(Long attachmentId);
}
