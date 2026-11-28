package com.example.securetask.user;

import com.example.securetask.common.NotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Retrouve l'utilisateur correspondant au jeton JWT (claim "sub" = nom d'utilisateur). */
@Component
public class CurrentUser {

    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public AppUser from(Jwt jwt) {
        return users.findByUsernameIgnoreCase(jwt.getSubject())
                .orElseThrow(() -> new NotFoundException("Utilisateur introuvable"));
    }
}
