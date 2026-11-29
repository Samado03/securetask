package com.example.securetask.task;

import jakarta.validation.constraints.NotNull;

public record TaskStatusUpdate(@NotNull TaskStatus status) {
}
