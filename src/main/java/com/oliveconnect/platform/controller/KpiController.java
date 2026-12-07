
package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.response.KpiResponse;
import com.oliveconnect.platform.entity.enums.TypeKPI;
import com.oliveconnect.platform.service.KpiService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Consultation des indicateurs de performance.
 *
 * La consultation est accessible aux responsables autorisés
 * et à l'administrateur.
 *
 * Les données affichées doivent respecter les droits liés
 * au sous-type de responsable.
 */
@RestController
@RequestMapping("/api/kpis")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('RESPONSABLE', 'ADMINISTRATEUR')")
public class KpiController {

    private final KpiService kpiService;

    /**
     * Calcul ou consultation des KPI pour une période donnée.
     */
    @GetMapping
    public ResponseEntity<List<KpiResponse>> getKpis(
            @RequestParam String periode,
            @RequestParam(required = false) TypeKPI type,
            @RequestParam(required = false) String zone
    ) {
        return ResponseEntity.ok(
                kpiService.compute(periode, type, zone)
        );
    }

    /**
     * Consultation du résumé des KPI.
     */
    @GetMapping("/summary")
    public ResponseEntity<List<KpiResponse>> summary(
            @RequestParam String periode
    ) {
        return ResponseEntity.ok(
                kpiService.summary(periode)
        );
    }

    /**
     * Calcul et mise en cache des KPI.
     *
     * Cette opération est réservée à l'administrateur.
     */
    @PostMapping("/cache")
    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public ResponseEntity<List<KpiResponse>> cache(
            @RequestParam String periode
    ) {
        return ResponseEntity.ok(
                kpiService.cacheComputed(periode)
        );
    }
}
