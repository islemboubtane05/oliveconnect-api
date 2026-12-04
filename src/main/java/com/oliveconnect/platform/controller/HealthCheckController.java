package com.oliveconnect.platform.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Contrôleur de test (Health Check)
 * Ce endpoint permet à chaque membre de l'équipe de vérifier que son API
 * Spring Boot démarre correctement sur le bon port (8092)
 */
@RestController
@RequestMapping("/api/health")
public class HealthCheckController {

    /**
     * Point d'entrée de test.
     * URL : GET http://localhost:8092/api/health
     * @return Un message confirmant le bon fonctionnement de l'API.
     */
    @GetMapping
    public String check() {
        return "OliveConnect API is running perfectly on port 8092!";
    }
}