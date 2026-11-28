package com.example.securetask;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * SecureTask API : API REST sécurisée de gestion de tâches.
 * Projet final DevSecOps (Spring Boot + JWT + CI/CD sécurisée + supervision).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class SecureTaskApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecureTaskApplication.class, args);
    }
}
