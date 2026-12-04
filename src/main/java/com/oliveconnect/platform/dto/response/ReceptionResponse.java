package com.oliveconnect.platform.dto.response;

import com.oliveconnect.platform.entity.enums.QualiteReception;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReceptionResponse {
    private String id;
    private String tourneeId;
    private String vergerNom;
    private Double poidsTotalKg;
    private QualiteReception qualite;
    private Instant dateReception;
}
