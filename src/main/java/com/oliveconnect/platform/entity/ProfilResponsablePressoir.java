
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
public class ProfilResponsablePressoir extends ProfilResponsable {

    private String nomPressoir;
    private Double capaciteTotale;
    private Double capaciteDisponible;
    private GeoJsonPoint localisationPressoir;
}
