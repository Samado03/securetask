package com.example.securetask.common;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, String> home() {
        return Map.of(
                "application", "SecureTask API",
                "documentation", "/swagger-ui.html",
                "health", "/actuator/health");
    }
}
