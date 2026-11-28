package com.example.securetask.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.securetask.common.NotFoundException;
import com.example.securetask.metrics.SecurityMetrics;
import com.example.securetask.user.AppUser;
import com.example.securetask.user.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Test unitaire du service (dépendances simulées avec Mockito, sans Spring ni base). */
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    TaskRepository repository;

    @Mock
    SecurityMetrics metrics;

    TaskService service;
    AppUser owner;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.UTC);
        service = new TaskService(repository, metrics, clock);
        owner = new AppUser("alice", "alice@example.com", "hash", Role.USER);
    }

    @Test
    void createAppliesDefaultsAndIncrementsMetric() {
        when(repository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskResponse created = service.create(owner, new TaskRequest("  Écrire le rapport  ", null, null, null, null));

        assertThat(created.title()).isEqualTo("Écrire le rapport");
        assertThat(created.status()).isEqualTo(TaskStatus.TODO);
        assertThat(created.priority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(created.overdue()).isFalse();
        verify(metrics).taskCreated();
    }

    @Test
    void overdueOnlyWhenPastDueAndNotDone() {
        Task task = new Task(owner);
        task.setTitle("t");
        task.setDueDate(LocalDate.of(2026, 6, 1));
        LocalDate today = LocalDate.of(2026, 6, 15);

        assertThat(TaskResponse.from(task, today).overdue()).isTrue();
        task.setStatus(TaskStatus.DONE);
        assertThat(TaskResponse.from(task, today).overdue()).isFalse();
        task.setStatus(TaskStatus.TODO);
        task.setDueDate(LocalDate.of(2026, 7, 1));
        assertThat(TaskResponse.from(task, today).overdue()).isFalse();
    }

    @Test
    void deleteOfUnknownTaskThrowsNotFound() {
        when(repository.findByIdAndOwner(42L, owner)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(owner, 42L)).isInstanceOf(NotFoundException.class);
        verify(repository, never()).delete(any(Task.class));
    }
}
