package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.response.UtilisateurResponse;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.security.CurrentUserService;
import com.oliveconnect.platform.service.AdminUtilisateurService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final CurrentUserService currentUserService;
    private final AdminUtilisateurService adminUtilisateurService;

    @GetMapping("/me")
    public ResponseEntity<UtilisateurResponse> me() {
        Utilisateur current = currentUserService.getCurrentUtilisateur();
        return ResponseEntity.ok(adminUtilisateurService.getMeWithProfile(current));
    }
}
