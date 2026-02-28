package com.taskmanager.service.impl;

import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.entity.Attachment;
import com.taskmanager.entity.Task;
import com.taskmanager.entity.User;
import com.taskmanager.exception.AccessDeniedException;
import com.taskmanager.exception.BadRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.repository.AttachmentRepository;
import com.taskmanager.repository.TaskRepository;
import com.taskmanager.security.SecurityUtils;
import com.taskmanager.service.AttachmentService;
import com.taskmanager.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttachmentServiceImpl implements AttachmentService {

    private final AttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;
    private final ProjectService projectService;
    private final SecurityUtils securityUtils;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Override
    public List<ApiResponse.AttachmentResponse> getTaskAttachments(Long taskId) {
        Task task = findTask(taskId);
        requireAccess(task.getProject().getId());
        return attachmentRepository.findByTaskId(taskId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ApiResponse.AttachmentResponse uploadAttachment(Long taskId, MultipartFile file) {
        Task task = findTask(taskId);
        requireAccess(task.getProject().getId());

        if (file.isEmpty()) throw new BadRequestException("File is empty");

        User uploader = securityUtils.getCurrentUser();

        try {
            Path dir = Paths.get(uploadDir, "tasks", taskId.toString());
            Files.createDirectories(dir);

            String storedName = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path filePath = dir.resolve(storedName);
            Files.write(filePath, file.getBytes());

            Attachment attachment = Attachment.builder()
                    .fileName(storedName)
                    .originalFileName(file.getOriginalFilename())
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .filePath(filePath.toString())
                    .task(task)
                    .uploader(uploader)
                    .build();

            return mapToResponse(attachmentRepository.save(attachment));
        } catch (IOException e) {
            throw new BadRequestException("Failed to save file: " + e.getMessage());
        }
    }

    @Override
    public Resource downloadAttachment(Long attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment", attachmentId));
        requireAccess(attachment.getTask().getProject().getId());

        try {
            Path path = Paths.get(attachment.getFilePath());
            Resource resource = new UrlResource(path.toUri());
            if (resource.exists()) return resource;
            throw new ResourceNotFoundException("File not found on server");
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("File not found: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public ApiResponse.MessageResponse deleteAttachment(Long attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment", attachmentId));

        if (!attachment.getUploader().getId().equals(securityUtils.getCurrentUserId())) {
            throw new AccessDeniedException("Only the uploader can delete this attachment");
        }

        try {
            Files.deleteIfExists(Paths.get(attachment.getFilePath()));
        } catch (IOException e) {
            // Log but continue - remove DB record regardless
        }

        attachmentRepository.delete(attachment);
        return ApiResponse.MessageResponse.builder().message("Attachment deleted").success(true).build();
    }

    private ApiResponse.AttachmentResponse mapToResponse(Attachment attachment) {
        return ApiResponse.AttachmentResponse.builder()
                .id(attachment.getId())
                .fileName(attachment.getFileName())
                .originalFileName(attachment.getOriginalFileName())
                .contentType(attachment.getContentType())
                .fileSize(attachment.getFileSize())
                .downloadUrl("/api/attachments/" + attachment.getId() + "/download")
                .uploader(ApiResponse.UserSummary.builder()
                        .id(attachment.getUploader().getId())
                        .username(attachment.getUploader().getUsername())
                        .build())
                .uploadedAt(attachment.getCreatedAt())
                .build();
    }

    private Task findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    private void requireAccess(Long projectId) {
        if (!projectService.isProjectMember(projectId, securityUtils.getCurrentUserId())) {
            throw new AccessDeniedException();
        }
    }
}
