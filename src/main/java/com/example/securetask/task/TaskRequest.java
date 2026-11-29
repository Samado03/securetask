package com.example.securetask.task;

import com.example.securetask.common.SafeText;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Données de création / modification d'une tâche. */
public record TaskRequest(
        @NotBlank @Size(max = 120) @SafeText String title,
        @Size(max = 2000) @SafeText(multiline = true) String description,
        TaskStatus status,
        TaskPriority priority,
        LocalDate dueDate) {
}
