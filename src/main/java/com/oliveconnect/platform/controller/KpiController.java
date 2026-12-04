package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.response.KpiResponse;
import com.oliveconnect.platform.entity.enums.TypeKPI;
import com.oliveconnect.platform.service.KpiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/kpis")
@PreAuthorize("hasAnyRole('RESPONSABLE_COLLECTE', 'RESPONSABLE_PRESSOIR', 'ADMINISTRATEUR')")
@RequiredArgsConstructor
public class KpiController {

    private final KpiService kpiService;

    @GetMapping
    public ResponseEntity<List<KpiResponse>> getKpis(
            @RequestParam String periode,
            @RequestParam(required = false) TypeKPI type,
            @RequestParam(required = false) String zone
    ) {
        return ResponseEntity.ok(kpiService.compute(periode, type, zone));
    }

    @GetMapping("/summary")
    public ResponseEntity<List<KpiResponse>> summary(@RequestParam String periode) {
        return ResponseEntity.ok(kpiService.summary(periode));
    }

    @PostMapping("/cache")
    @PreAuthorize("hasRole('ADMINISTRATEUR')")
    public ResponseEntity<List<KpiResponse>> cache(@RequestParam String periode) {
        return ResponseEntity.ok(kpiService.cacheComputed(periode));
    }
}
