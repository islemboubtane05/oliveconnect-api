package com.oliveconnect.platform.entity;

import com.oliveconnect.platform.entity.enums.StatutRessource;
import com.oliveconnect.platform.entity.enums.TypeRessource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "ressources")
@CompoundIndex(name = "type_statut_idx", def = "{'type': 1, 'statut': 1}")
public class Ressource {

    @Id
    private String id;

    private TypeRessource type;
    private String nom;
    private StatutRessource statut;
    private Double capacite;

    @Indexed
    private String gestionnaireId;

    private String nomEntrepot;
}
