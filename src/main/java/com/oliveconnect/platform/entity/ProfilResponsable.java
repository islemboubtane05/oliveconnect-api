package com.oliveconnect.platform.entity;

import com.oliveconnect.platform.entity.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "profils_responsables")
@CompoundIndex(name = "role_zone_idx", def = "{'role': 1, 'zoneAffectee': 1}")
public class ProfilResponsable {

    @Id
    private String id;

    @Indexed(unique = true)
    private String utilisateurId;

    private Role role;
    private String zoneAffectee;
    private Integer demandesEnAttente;
    private String tourneeEnCours;
    private String pressoirId;
    private Double capaciteDisponible;
    private EntrepotPrincipal entrepotPrincipal;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EntrepotPrincipal {
        private String nom;
        private GeoJsonPoint localisation;
    }
}
