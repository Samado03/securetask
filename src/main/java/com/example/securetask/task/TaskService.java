package com.example.securetask.task;

import com.example.securetask.common.NotFoundException;
import com.example.securetask.metrics.SecurityMetrics;
import com.example.securetask.user.AppUser;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TaskService {

    private final TaskRepository tasks;
    private final SecurityMetrics metrics;
    private final Clock clock;

    public TaskService(TaskRepository tasks, SecurityMetrics metrics, Clock clock) {
        this.tasks = tasks;
        this.metrics = metrics;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> list(AppUser owner, TaskStatus status, String search, Pageable pageable) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        LocalDate today = LocalDate.now(clock);
        Specification<Task> spec = TaskSpecifications.ownedBy(owner);
        if (status != null) {
            spec = spec.and(TaskSpecifications.hasStatus(status));
        }
        if (cleanSearch != null) {
            spec = spec.and(TaskSpecifications.titleContains(cleanSearch));
        }
        return tasks.findAll(spec, pageable).map(t -> TaskResponse.from(t, today));
    }

    @Transactional(readOnly = true)
    public TaskResponse get(AppUser owner, Long id) {
        return TaskResponse.from(find(owner, id), LocalDate.now(clock));
    }

    public TaskResponse create(AppUser owner, TaskRequest request) {
        Task task = new Task(owner);
        apply(task, request);
        Task saved = tasks.save(task);
        metrics.taskCreated();
        return TaskResponse.from(saved, LocalDate.now(clock));
    }

    public TaskResponse update(AppUser owner, Long id, TaskRequest request) {
        Task task = find(owner, id);
        apply(task, request);
        return TaskResponse.from(tasks.saveAndFlush(task), LocalDate.now(clock));
    }

    public TaskResponse updateStatus(AppUser owner, Long id, TaskStatus status) {
        Task task = find(owner, id);
        task.setStatus(status);
        return TaskResponse.from(tasks.saveAndFlush(task), LocalDate.now(clock));
    }

    public void delete(AppUser owner, Long id) {
        tasks.delete(find(owner, id));
    }

    /**
     * Recherche limitée aux tâches du propriétaire. Une tâche d'un autre utilisateur renvoie 404
     * (et non 403) pour ne pas révéler son existence.
     */
    private Task find(AppUser owner, Long id) {
        return tasks.findByIdAndOwner(id, owner).orElseThrow(() -> new NotFoundException("Tâche introuvable"));
    }

    private static void apply(Task task, TaskRequest request) {
        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        if (request.status() != null) {
            task.setStatus(request.status());
        }
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        task.setDueDate(request.dueDate());
    }
}
