package com.example.securetask.common;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, String> home() {
        // Pas de lien vers /actuator/health : en production, Actuator est sur le port interne 8081
        // (non publié), le lien renverrait 401 sur le port public.
        return Map.of(
                "application", "SecureTask API",
                "documentation", "/swagger-ui.html");
    }
}
