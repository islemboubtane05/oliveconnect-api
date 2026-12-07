
package com.oliveconnect.platform.entity;

import lombok.*;
import lombok.experimental.SuperBuilder;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "profils_responsables")
public class ProfilResponsableLogistique extends ProfilResponsable {

    private EntrepotPrincipal entrepotPrincipal;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EntrepotPrincipal {

        private String nom;
        private GeoJsonPoint localisation;
    }
}
