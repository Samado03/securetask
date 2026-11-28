package com.example.securetask.auth;

/** Réponse de connexion : jeton JWT à envoyer dans l'en-tête "Authorization: Bearer ...". */
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
