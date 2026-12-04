package com.oliveconnect.platform.mapper;

import com.oliveconnect.platform.dto.response.PublicVergerResponse;
import com.oliveconnect.platform.dto.response.VergerResponse;
import com.oliveconnect.platform.entity.Verger;

public final class VergerMapper {

    private VergerMapper() {
    }

    public static PublicVergerResponse toPublicResponse(Verger v) {
        Double lng = v.getLocalisation() != null ? v.getLocalisation().getX() : null;
        Double lat = v.getLocalisation() != null ? v.getLocalisation().getY() : null;
        return PublicVergerResponse.builder()
                .id(v.getId())
                .nom(v.getNom())
                .zone(v.getZone())
                .variete(v.getVariete())
                .longitude(lng)
                .latitude(lat)
                .indiceMaturite(v.getDerniereMaturite() != null ? v.getDerniereMaturite().getIndice() : null)
                .statutRecolte(v.getStatutRecolte())
                .build();
    }

    public static VergerResponse toResponse(Verger v) {
        Double lng = v.getLocalisation() != null ? v.getLocalisation().getX() : null;
        Double lat = v.getLocalisation() != null ? v.getLocalisation().getY() : null;
        return VergerResponse.builder()
                .id(v.getId())
                .nom(v.getNom())
                .zone(v.getZone())
                .variete(v.getVariete())
                .longitude(lng)
                .latitude(lat)
                .agriculteurId(v.getAgriculteurId())
                .statutRecolte(v.getStatutRecolte())
                .derniereMaturite(v.getDerniereMaturite())
                .rendementActuel(v.getRendementActuel())
                .historique(v.getHistorique())
                .build();
    }
}
