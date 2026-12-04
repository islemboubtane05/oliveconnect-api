package com.oliveconnect.platform.dto.response;

import com.oliveconnect.platform.entity.DeclarationCollecte;
import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import com.oliveconnect.platform.entity.enums.TypeDeclaration;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeclarationResponse {
    private String id;
    private DeclarationCollecte.VergerSnapshot verger;
    private DeclarationCollecte.AgriculteurSnapshot agriculteur;
    private TypeDeclaration type;
    private Double quantiteEstimee;
    private Instant datePrevue;
    private String tourneeId;
    private StatutDeclaration statutActuel;
    private List<DeclarationCollecte.HistoriqueStatut> historiqueStatuts;
}
