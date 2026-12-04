package com.oliveconnect.platform.dto.response;

import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.enums.StatutTournee;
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
public class TourneeResponse {
    private String id;
    private Instant dateDebut;
    private Instant dateFin;
    private StatutTournee statut;
    private Tournee.ChefEquipeSnapshot chefEquipe;
    private String chefEquipeId;
    private String responsableCollecteId;
    private Tournee.VergerConcerneSnapshot vergerConcerne;
    private List<Tournee.RessourceSnapshot> ressources;
    private Double quantiteRecolteeKg;
}
