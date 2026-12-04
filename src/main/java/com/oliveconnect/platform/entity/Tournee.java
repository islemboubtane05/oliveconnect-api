package com.oliveconnect.platform.entity;

import com.oliveconnect.platform.entity.enums.StatutTournee;
import com.oliveconnect.platform.entity.enums.TypeRessource;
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
@Document(collection = "tournees")
@CompoundIndexes({
        @CompoundIndex(name = "statut_debut_idx", def = "{'statut': 1, 'dateDebut': 1}"),
        @CompoundIndex(name = "verger_id_idx", def = "{'vergerConcerne.id': 1}"),
        @CompoundIndex(name = "ressource_id_idx", def = "{'ressources.ressourceId': 1}")
})
public class Tournee {

    @Id
    private String id;

    private Instant dateDebut;
    private Instant dateFin;
    private StatutTournee statut;
    private ChefEquipeSnapshot chefEquipe;

    @Indexed
    private String chefEquipeId;

    private String responsableCollecteId;
    private VergerConcerneSnapshot vergerConcerne;
    private List<RessourceSnapshot> ressources;
    private Double quantiteRecolteeKg;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChefEquipeSnapshot {
        private String id;
        private String nom;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VergerConcerneSnapshot {
        private String id;
        private String nom;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RessourceSnapshot {
        private String ressourceId;
        private TypeRessource type;
        private String nom;
        private Double capacite;
    }
}
