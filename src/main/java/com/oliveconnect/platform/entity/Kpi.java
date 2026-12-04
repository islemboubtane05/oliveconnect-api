package com.oliveconnect.platform.entity;

import com.oliveconnect.platform.entity.enums.TypeKPI;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "kpis")
@CompoundIndex(name = "periode_type_zone_idx", def = "{'periode': 1, 'typeKPI': 1, 'zone': 1}")
public class Kpi {

    @Id
    private String id;

    private String periode;
    private TypeKPI typeKPI;
    private VergerRef verger;
    private String zone;
    private Double valeur;
    private String unite;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VergerRef {
        private String id;
        private String nom;
    }
}
