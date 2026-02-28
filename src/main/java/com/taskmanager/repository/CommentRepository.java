package com.taskmanager.repository;

import com.taskmanager.entity.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    Page<Comment> findByTaskIdAndParentCommentIsNull(Long taskId, Pageable pageable);
    List<Comment> findByParentCommentId(Long parentCommentId);
    long countByTaskId(Long taskId);
}
