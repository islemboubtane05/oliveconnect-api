package com.oliveconnect.platform.controller;

import com.oliveconnect.platform.dto.response.PublicVergerResponse;
import com.oliveconnect.platform.entity.enums.IndiceMaturite;
import com.oliveconnect.platform.entity.enums.StatutRecolte;
import com.oliveconnect.platform.service.VergerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public/vergers")
@RequiredArgsConstructor
public class PublicVergerController {

    private final VergerService vergerService;

    @GetMapping
    public ResponseEntity<List<PublicVergerResponse>> listPublic(
            @RequestParam(required = false) String zone,
            @RequestParam(required = false) String variete,
            @RequestParam(required = false) StatutRecolte statutRecolte,
            @RequestParam(required = false) IndiceMaturite indice
    ) {
        return ResponseEntity.ok(vergerService.listPublic(zone, variete, statutRecolte, indice));
    }

    @GetMapping("/near")
    public ResponseEntity<List<PublicVergerResponse>> findNear(
            @RequestParam double lng,
            @RequestParam double lat,
            @RequestParam(defaultValue = "10") double radiusKm
    ) {
        return ResponseEntity.ok(vergerService.findNear(lng, lat, radiusKm));
    }
}
