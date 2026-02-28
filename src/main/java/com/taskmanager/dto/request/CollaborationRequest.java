package com.taskmanager.dto.request;

import com.taskmanager.enums.ProjectRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

public class CollaborationRequest {

    @Data
    public static class CreateProject {
        @NotBlank(message = "Project name is required")
        @Size(max = 100)
        private String name;

        @Size(max = 1000)
        private String description;

        @Size(max = 7)
        private String color = "#3B82F6";
    }

    @Data
    public static class UpdateProject {
        @Size(max = 100)
        private String name;

        @Size(max = 1000)
        private String description;

        @Size(max = 7)
        private String color;
    }

    @Data
    public static class InviteMember {
        @NotBlank
        @Email
        private String email;

        @NotNull
        private ProjectRole role = ProjectRole.MEMBER;
    }

    @Data
    public static class UpdateMemberRole {
        @NotNull
        private ProjectRole role;
    }

    @Data
    public static class AddComment {
        @NotBlank(message = "Comment content is required")
        @Size(max = 5000)
        private String content;

        private Long parentCommentId; // for replies
    }

    @Data
    public static class UpdateComment {
        @NotBlank
        @Size(max = 5000)
        private String content;
    }

    @Data
    public static class UpdateProfile {
        @Size(max = 50)
        private String firstName;

        @Size(max = 50)
        private String lastName;

        @Size(max = 500)
        private String bio;
    }
}
