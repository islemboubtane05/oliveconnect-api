package com.oliveconnect.platform.dto.request;

import com.oliveconnect.platform.entity.enums.QualiteReception;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class ReceptionRequest {
    @NotBlank(message = "La tournée est obligatoire")
    private String tourneeId;

    @NotNull(message = "Le poids total est obligatoire")
    @Positive(message = "Le poids total doit être positif")
    private Double poidsTotalKg;

    @NotNull(message = "La qualité est obligatoire")
    private QualiteReception qualite;
}
