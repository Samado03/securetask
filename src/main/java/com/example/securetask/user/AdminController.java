package com.example.securetask.user;

import com.example.securetask.task.TaskRepository;
import com.example.securetask.task.TaskStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints réservés au rôle ADMIN (double protection : URL + annotation). */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final UserRepository users;
    private final TaskRepository tasks;

    public AdminController(UserRepository users, TaskRepository tasks) {
        this.users = users;
        this.tasks = tasks;
    }

    @GetMapping("/users")
    @Operation(summary = "Liste des utilisateurs")
    public List<UserResponse> listUsers() {
        return users.findAll(Sort.by("id")).stream().map(UserResponse::from).toList();
    }

    @GetMapping("/stats")
    @Operation(summary = "Statistiques globales")
    public Map<String, Object> stats() {
        Map<TaskStatus, Long> byStatus = new EnumMap<>(TaskStatus.class);
        for (TaskStatus status : TaskStatus.values()) {
            byStatus.put(status, tasks.countByStatus(status));
        }
        return Map.of("users", users.count(), "tasks", tasks.count(), "tasksByStatus", byStatus);
    }
}
