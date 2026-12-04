package com.oliveconnect.platform.dto.response;

import com.oliveconnect.platform.entity.enums.StatutRessource;
import com.oliveconnect.platform.entity.enums.TypeRessource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RessourceResponse {
    private String id;
    private TypeRessource type;
    private String nom;
    private StatutRessource statut;
    private Double capacite;
    private String gestionnaireId;
    private String nomEntrepot;
}
