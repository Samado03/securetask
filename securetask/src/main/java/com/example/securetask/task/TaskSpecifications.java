package com.example.securetask.task;

import com.example.securetask.user.AppUser;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * Critères de recherche construits avec l'API Criteria de JPA : toutes les valeurs sont
 * envoyées comme paramètres liés (pas de concaténation SQL), donc pas d'injection SQL possible.
 */
final class TaskSpecifications {

    private TaskSpecifications() {
    }

    static Specification<Task> ownedBy(AppUser owner) {
        return (root, query, cb) -> cb.equal(root.get("owner"), owner);
    }

    static Specification<Task> hasStatus(TaskStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<Task> titleContains(String search) {
        // Échappe les jokers LIKE (% et _) saisis par l'utilisateur
        String escaped = search.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return (root, query, cb) -> cb.like(cb.lower(root.get("title")), "%" + escaped + "%", '\\');
    }
}
