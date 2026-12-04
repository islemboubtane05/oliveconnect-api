package com.oliveconnect.platform.mapper;

import com.oliveconnect.platform.dto.response.DeclarationResponse;
import com.oliveconnect.platform.entity.DeclarationCollecte;

public final class DeclarationMapper {

    private DeclarationMapper() {
    }

    public static DeclarationResponse toResponse(DeclarationCollecte d) {
        return DeclarationResponse.builder()
                .id(d.getId())
                .verger(d.getVerger())
                .agriculteur(d.getAgriculteur())
                .type(d.getType())
                .quantiteEstimee(d.getQuantiteEstimee())
                .datePrevue(d.getDatePrevue())
                .tourneeId(d.getTourneeId())
                .statutActuel(d.getStatutActuel())
                .historiqueStatuts(d.getHistoriqueStatuts())
                .build();
    }
}
