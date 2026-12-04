package com.oliveconnect.platform.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.oliveconnect.platform.entity.Kpi;
import com.oliveconnect.platform.entity.enums.TypeKPI;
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
@JsonInclude(JsonInclude.Include.NON_NULL)
public class KpiResponse {
    private String id;
    private String periode;
    private TypeKPI typeKPI;
    private Kpi.VergerRef verger;
    private String zone;
    private Double valeur;
    private String unite;
}
