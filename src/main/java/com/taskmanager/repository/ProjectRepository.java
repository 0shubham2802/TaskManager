package com.taskmanager.repository;

import com.taskmanager.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByOwnerIdAndArchivedFalse(Long ownerId);

    @Query("SELECT p FROM Project p JOIN p.members m WHERE m.user.id = :userId AND p.archived = false")
    List<Project> findProjectsByMemberId(Long userId);

    @Query("SELECT p FROM Project p WHERE (p.owner.id = :userId OR EXISTS (SELECT m FROM ProjectMember m WHERE m.project = p AND m.user.id = :userId)) AND p.archived = false")
    List<Project> findAllProjectsForUser(Long userId);

    Optional<Project> findByIdAndArchivedFalse(Long id);

    boolean existsByNameAndOwnerId(String name, Long ownerId);
}
