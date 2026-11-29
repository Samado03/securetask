package com.example.securetask.task;

import java.time.Instant;
import java.time.LocalDate;

public record TaskResponse(Long id, String title, String description, TaskStatus status, TaskPriority priority,
                           LocalDate dueDate, boolean overdue, Instant createdAt, Instant updatedAt) {

    public static TaskResponse from(Task task, LocalDate today) {
        boolean overdue = task.getDueDate() != null
                && task.getStatus() != TaskStatus.DONE
                && task.getDueDate().isBefore(today);
        return new TaskResponse(task.getId(), task.getTitle(), task.getDescription(), task.getStatus(),
                task.getPriority(), task.getDueDate(), overdue, task.getCreatedAt(), task.getUpdatedAt());
    }
}
