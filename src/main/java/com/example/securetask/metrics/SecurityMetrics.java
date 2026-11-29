package com.example.securetask.metrics;

import com.example.securetask.task.TaskRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * Métriques métier et sécurité exposées sur /actuator/prometheus et affichées dans Grafana :
 * - securetask_auth_login_total{outcome="success|failure|locked"}
 * - securetask_auth_lockouts_total
 * - securetask_auth_registrations_total
 * - securetask_task_creations_total
 * - securetask_tasks_stored (nombre de tâches en base)
 */
@Component
public class SecurityMetrics {

    private final MeterRegistry registry;
    private final Counter lockouts;
    private final Counter registrations;
    private final Counter tasksCreated;

    public SecurityMetrics(MeterRegistry registry, TaskRepository tasks) {
        this.registry = registry;
        this.lockouts = Counter.builder("securetask.auth.lockouts")
                .description("Comptes bloqués après trop d'échecs de connexion").register(registry);
        this.registrations = Counter.builder("securetask.auth.registrations")
                .description("Inscriptions réussies").register(registry);
        this.tasksCreated = Counter.builder("securetask.task.creations")
                .description("Tâches créées").register(registry);
        Gauge.builder("securetask.tasks.stored", tasks, TaskRepository::count)
                .description("Nombre total de tâches en base").register(registry);
        // Pré-enregistre les 3 séries pour qu'elles apparaissent à 0 dans Grafana dès le démarrage
        for (String outcome : new String[] {"success", "failure", "locked"}) {
            loginCounter(outcome);
        }
    }

    public void login(String outcome) {
        loginCounter(outcome).increment();
    }

    public void lockout() {
        lockouts.increment();
    }

    public void registration() {
        registrations.increment();
    }

    public void taskCreated() {
        tasksCreated.increment();
    }

    private Counter loginCounter(String outcome) {
        return Counter.builder("securetask.auth.login")
                .description("Tentatives de connexion par résultat")
                .tag("outcome", outcome)
                .register(registry);
    }
}
