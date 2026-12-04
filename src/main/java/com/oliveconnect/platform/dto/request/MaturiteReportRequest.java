package com.oliveconnect.platform.dto.request;

import com.oliveconnect.platform.entity.enums.IndiceMaturite;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MaturiteReportRequest {
    @NotNull(message = "L'indice de maturité est obligatoire")
    private IndiceMaturite indice;

    private String probleme;
}
