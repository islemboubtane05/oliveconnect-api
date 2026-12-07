
package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.request.RessourceRequest;
import com.oliveconnect.platform.dto.request.UpdateRessourceStatutRequest;
import com.oliveconnect.platform.dto.response.RessourceResponse;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.enums.StatutRessource;
import com.oliveconnect.platform.entity.enums.TypeRessource;
import com.oliveconnect.platform.service.RessourceService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/ressources")
@RequiredArgsConstructor
public class RessourceController {

    private final RessourceService ressourceService;

    /**
     * Consultation des ressources.
     *
     * Accessible au responsable logistique, au responsable collecte
     * et à l'administrateur.
     *
     * Le service doit contrôler les sous-types autorisés.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('RESPONSABLE', 'ADMINISTRATEUR')")
    public ResponseEntity<List<RessourceResponse>> list(
            @RequestParam(required = false) TypeRessource type,
            @RequestParam(required = false) StatutRessource statut
    ) {
        return ResponseEntity.ok(
                ressourceService.list(type, statut)
        );
    }

    /**
     * Création d'une ressource par le responsable logistique.
     */
    @PostMapping
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<RessourceResponse> create(
            @Valid @RequestBody RessourceRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ressourceService.create(request));
    }

    /**
     * Modification d'une ressource par le responsable logistique.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<RessourceResponse> update(
            @PathVariable String id,
            @Valid @RequestBody RessourceRequest request
    ) {
        return ResponseEntity.ok(
                ressourceService.update(id, request)
        );
    }

    /**
     * Suppression d'une ressource par le responsable logistique.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<Void> delete(
            @PathVariable String id
    ) {
        ressourceService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Mise à jour du statut d'une ressource.
     */
    @PatchMapping("/{id}/statut")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<RessourceResponse> updateStatut(
            @PathVariable String id,
            @Valid @RequestBody UpdateRessourceStatutRequest request
    ) {
        return ResponseEntity.ok(
                ressourceService.updateStatut(id, request.getStatut())
        );
    }

    /**
     * Calendrier des disponibilités.
     *
     * Utilisé par la logistique et la collecte pour vérifier
     * les ressources disponibles avant la planification.
     */
    @GetMapping("/calendrier")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<List<Tournee>> calendrier(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) String ressourceId,
            @RequestParam(required = false) TypeRessource type
    ) {
        return ResponseEntity.ok(
                ressourceService.calendrier(from, to, ressourceId, type)
        );
    }
}
