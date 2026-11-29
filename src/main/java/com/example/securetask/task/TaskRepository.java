package com.example.securetask.task;

import com.example.securetask.user.AppUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Accès aux tâches. Les lectures passent toujours par le propriétaire (anti-IDOR). */
public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    Optional<Task> findByIdAndOwner(Long id, AppUser owner);

    long countByStatus(TaskStatus status);
}
