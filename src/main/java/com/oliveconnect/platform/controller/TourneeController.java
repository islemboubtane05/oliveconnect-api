
package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.request.TourneeAvancementRequest;
import com.oliveconnect.platform.dto.request.TourneeRequest;
import com.oliveconnect.platform.dto.response.TourneeResponse;
import com.oliveconnect.platform.entity.enums.StatutTournee;
import com.oliveconnect.platform.service.TourneeService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/tournees")
@RequiredArgsConstructor
public class TourneeController {

    private final TourneeService tourneeService;

    /**
     * Création d'une tournée.
     * Réservée au responsable de collecte.
     *
     * Le service doit vérifier le sous-type RESPONSABLE_COLLECTE.
     */
    @PostMapping
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<TourneeResponse> create(
            @Valid @RequestBody TourneeRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(tourneeService.create(request));
    }

    /**
     * Liste des tournées pour les responsables et l'administrateur.
     *
     * Le service doit appliquer les règles de visibilité
     * selon le sous-type du responsable.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('RESPONSABLE', 'ADMINISTRATEUR')")
    public ResponseEntity<Page<TourneeResponse>> list(
            @RequestParam(required = false) StatutTournee statut,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                tourneeService.list(statut, from, to, page, size)
        );
    }

    /**
     * Tournées affectées au chef d'équipe connecté.
     *
     * Le service doit vérifier le sous-type CHEF_EQUIPE
     * et ne retourner que ses tournées.
     */
    @GetMapping("/mine")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<Page<TourneeResponse>> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(tourneeService.listMine(page, size));
    }

    /**
     * Historique et suivi des tournées de l'agriculteur connecté.
     *
     * Le service doit filtrer les tournées selon ses propres vergers
     * et déclarations.
     */
    @GetMapping("/for-farmer")
    @PreAuthorize("hasRole('AGRICULTEUR')")
    public ResponseEntity<Page<TourneeResponse>> forFarmer(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                tourneeService.listForFarmer(page, size)
        );
    }

    /**
     * Consultation d'une tournée.
     *
     * Le service doit vérifier que l'utilisateur a le droit
     * de consulter cette tournée.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('RESPONSABLE', 'AGRICULTEUR', 'ADMINISTRATEUR')")
    public ResponseEntity<TourneeResponse> getById(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(tourneeService.getById(id));
    }

    /**
     * Modification d'une tournée par le responsable de collecte.
     *
     * Le service doit vérifier le sous-type et interdire
     * la modification lorsque la tournée est EN_COURS.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<TourneeResponse> update(
            @PathVariable String id,
            @Valid @RequestBody TourneeRequest request
    ) {
        return ResponseEntity.ok(
                tourneeService.update(id, request)
        );
    }

    /**
     * Démarrage d'une tournée par le chef d'équipe affecté.
     */
    @PostMapping("/{id}/demarrer")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<TourneeResponse> start(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(tourneeService.start(id));
    }

    /**
     * Mise à jour de l'avancement sur le terrain.
     */
    @PatchMapping("/{id}/avancement")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<TourneeResponse> updateAvancement(
            @PathVariable String id,
            @Valid @RequestBody TourneeAvancementRequest request
    ) {
        return ResponseEntity.ok(
                tourneeService.updateAvancement(
                        id,
                        request.getQuantiteRecolteeKg()
                )
        );
    }

    /**
     * Terminaison d'une tournée par le chef d'équipe affecté.
     */
    @PostMapping("/{id}/terminer")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<TourneeResponse> finish(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(tourneeService.finish(id));
    }

    /**
     * Annulation par le responsable de collecte.
     *
     * Le service doit interdire l'annulation d'une tournée EN_COURS.
     */
    @PostMapping("/{id}/annuler")
    @PreAuthorize("hasRole('RESPONSABLE')")
    public ResponseEntity<TourneeResponse> cancel(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(tourneeService.cancel(id));
    }
}
