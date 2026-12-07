package com.oliveconnect.platform.entity;

import com.oliveconnect.platform.entity.enums.StatutDeclaration;
import com.oliveconnect.platform.entity.enums.TypeDeclaration;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "declarations_collecte")
@CompoundIndexes({
        @CompoundIndex(
                name = "agri_statut_idx",
                def = "{'agriculteur.id': 1, 'statutActuel': 1}"
        ),
        @CompoundIndex(
                name = "zone_statut_idx",
                def = "{'verger.zone': 1, 'statutActuel': 1}"
        ),
        @CompoundIndex(
                name = "verger_id_idx",
                def = "{'verger.id': 1}"
        )
})
public class DeclarationCollecte {

    @Id
    private String id;

    private VergerSnapshot verger;
    private AgriculteurSnapshot agriculteur;

    private TypeDeclaration type;
    private Double quantiteEstimee;
    private Instant datePrevue;

    @Indexed
    private String tourneeId;

    private StatutDeclaration statutActuel;
    private List<HistoriqueStatut> historiqueStatuts;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VergerSnapshot {
        private String id;
        private String nom;
        private String zone;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AgriculteurSnapshot {
        private String id;
        private String numero;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HistoriqueStatut {
        private StatutDeclaration statut;
        private Instant date;
    }
}