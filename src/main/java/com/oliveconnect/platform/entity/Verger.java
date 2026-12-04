package com.oliveconnect.platform.entity;

import com.oliveconnect.platform.entity.enums.IndiceMaturite;
import com.oliveconnect.platform.entity.enums.QualiteOlive;
import com.oliveconnect.platform.entity.enums.StatutRecolte;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "vergers")
@CompoundIndex(name = "zone_statut_idx", def = "{'zone': 1, 'statutRecolte': 1}")
public class Verger {

    @Id
    private String id;

    private String nom;
    private String zone;

    @Indexed
    private String variete;

    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private GeoJsonPoint localisation;

    @Indexed
    private String agriculteurId;

    private StatutRecolte statutRecolte;
    private DerniereMaturite derniereMaturite;
    private RendementActuel rendementActuel;
    private List<HistoriqueRecolte> historique;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DerniereMaturite {
        private IndiceMaturite indice;
        private Instant dateSignalement;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RendementActuel {
        private Double kgHa;
        private QualiteOlive qualite;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HistoriqueRecolte {
        private Instant date;
        private Double quantite;
        private String qualite;
    }
}
