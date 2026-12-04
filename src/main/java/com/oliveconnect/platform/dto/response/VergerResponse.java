package com.oliveconnect.platform.dto.response;

import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.StatutRecolte;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VergerResponse {
    private String id;
    private String nom;
    private String zone;
    private String variete;
    private Double longitude;
    private Double latitude;
    private String agriculteurId;
    private StatutRecolte statutRecolte;
    private Verger.DerniereMaturite derniereMaturite;
    private Verger.RendementActuel rendementActuel;
    private List<Verger.HistoriqueRecolte> historique;
}
