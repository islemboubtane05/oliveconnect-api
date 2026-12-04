package com.oliveconnect.platform.mapper;

import com.oliveconnect.platform.dto.response.TourneeResponse;
import com.oliveconnect.platform.entity.Tournee;

public final class TourneeMapper {

    private TourneeMapper() {
    }

    public static TourneeResponse toResponse(Tournee t) {
        return TourneeResponse.builder()
                .id(t.getId())
                .dateDebut(t.getDateDebut())
                .dateFin(t.getDateFin())
                .statut(t.getStatut())
                .chefEquipe(t.getChefEquipe())
                .chefEquipeId(t.getChefEquipeId())
                .responsableCollecteId(t.getResponsableCollecteId())
                .vergerConcerne(t.getVergerConcerne())
                .ressources(t.getRessources())
                .quantiteRecolteeKg(t.getQuantiteRecolteeKg())
                .build();
    }
}
