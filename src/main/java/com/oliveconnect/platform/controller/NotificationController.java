
package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.response.NotificationResponse;
import com.oliveconnect.platform.service.NotificationService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Gestion des notifications de l'utilisateur connecté.
 *
 * Tous les profils authentifiés peuvent consulter leurs propres
 * notifications : agriculteur, responsable et administrateur.
 *
 * Le service doit impérativement vérifier le propriétaire
 * de chaque notification.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * Liste les notifications de l'utilisateur connecté.
     *
     * lue :
     * - true : notifications lues ;
     * - false : notifications non lues ;
     * - null : toutes les notifications.
     */
    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> list(
            @RequestParam(required = false) Boolean lue,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                notificationService.listOwn(lue, page, size)
        );
    }

    /**
     * Marque une notification appartenant à l'utilisateur
     * connecté comme lue.
     */
    @PatchMapping("/{id}/lue")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(
                notificationService.markAsRead(id)
        );
    }

    /**
     * Marque toutes les notifications de l'utilisateur connecté
     * comme lues.
     */
    @PostMapping("/lire-tout")
    public ResponseEntity<Void> markAllAsRead() {

        notificationService.markAllAsRead();

        return ResponseEntity.noContent().build();
    }
}
