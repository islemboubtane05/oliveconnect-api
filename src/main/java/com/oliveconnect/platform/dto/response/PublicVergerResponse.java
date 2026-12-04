package com.oliveconnect.platform.dto.response;

import com.oliveconnect.platform.entity.enums.IndiceMaturite;
import com.oliveconnect.platform.entity.enums.StatutRecolte;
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
public class PublicVergerResponse {
    private String id;
    private String nom;
    private String zone;
    private String variete;
    private Double longitude;
    private Double latitude;
    private IndiceMaturite indiceMaturite;
    private StatutRecolte statutRecolte;
}
