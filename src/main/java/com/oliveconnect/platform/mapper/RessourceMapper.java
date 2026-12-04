package com.oliveconnect.platform.mapper;

import com.oliveconnect.platform.dto.response.RessourceResponse;
import com.oliveconnect.platform.entity.Ressource;

public final class RessourceMapper {

    private RessourceMapper() {
    }

    public static RessourceResponse toResponse(Ressource r) {
        return RessourceResponse.builder()
                .id(r.getId())
                .type(r.getType())
                .nom(r.getNom())
                .statut(r.getStatut())
                .capacite(r.getCapacite())
                .gestionnaireId(r.getGestionnaireId())
                .nomEntrepot(r.getNomEntrepot())
                .build();
    }
}
