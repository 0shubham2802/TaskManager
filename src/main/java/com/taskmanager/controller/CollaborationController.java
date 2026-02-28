package com.taskmanager.controller;

import com.taskmanager.dto.request.CollaborationRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.service.AttachmentService;
import com.taskmanager.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

// ─── Comment Controller ───────────────────────────────────────────────────────
@RestController
@RequestMapping("/api/tasks/{taskId}/comments")
@RequiredArgsConstructor
class CommentController {

    private final CommentService commentService;

    @GetMapping
    public ResponseEntity<ApiResponse.PageResponse<ApiResponse.CommentResponse>> getComments(
            @PathVariable Long taskId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(commentService.getTaskComments(taskId, PageRequest.of(page, size)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse.CommentResponse> addComment(
            @PathVariable Long taskId,
            @Valid @RequestBody CollaborationRequest.AddComment request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(commentService.addComment(taskId, request));
    }

    @PutMapping("/{commentId}")
    public ResponseEntity<ApiResponse.CommentResponse> updateComment(
            @PathVariable Long taskId,
            @PathVariable Long commentId,
            @Valid @RequestBody CollaborationRequest.UpdateComment request) {
        return ResponseEntity.ok(commentService.updateComment(commentId, request));
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<ApiResponse.MessageResponse> deleteComment(
            @PathVariable Long taskId,
            @PathVariable Long commentId) {
        return ResponseEntity.ok(commentService.deleteComment(commentId));
    }
}

// ─── Attachment Controller ────────────────────────────────────────────────────
@RestController
@RequestMapping("/api/tasks/{taskId}/attachments")
@RequiredArgsConstructor
class AttachmentController {

    private final AttachmentService attachmentService;

    @GetMapping
    public ResponseEntity<List<ApiResponse.AttachmentResponse>> getAttachments(@PathVariable Long taskId) {
        return ResponseEntity.ok(attachmentService.getTaskAttachments(taskId));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse.AttachmentResponse> uploadAttachment(
            @PathVariable Long taskId,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(attachmentService.uploadAttachment(taskId, file));
    }

    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<Resource> downloadAttachment(@PathVariable Long attachmentId) {
        Resource resource = attachmentService.downloadAttachment(attachmentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @DeleteMapping("/{attachmentId}")
    public ResponseEntity<ApiResponse.MessageResponse> deleteAttachment(
            @PathVariable Long taskId,
            @PathVariable Long attachmentId) {
        return ResponseEntity.ok(attachmentService.deleteAttachment(attachmentId));
    }
}
