package com.example.securetask.auth;

import com.example.securetask.common.SafeText;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Données d'inscription, validées avant tout traitement. */
public record RegisterRequest(
        @NotBlank
        @Size(min = 3, max = 50)
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "lettres, chiffres, '.', '_' ou '-' uniquement")
        String username,

        @NotBlank
        @Email
        @SafeText
        @Size(max = 255)
        String email,

        // Politique de mot de passe : 12 à 72 caractères (limite BCrypt), au moins une minuscule,
        // une majuscule et un chiffre.
        @NotBlank
        @Size(min = 12, max = 72)
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
                message = "doit contenir au moins une minuscule, une majuscule et un chiffre")
        String password) {

    @Override
    public String toString() {
        // Ne jamais journaliser le mot de passe
        return "RegisterRequest[username=" + username + ", email=" + email + "]";
    }
}
