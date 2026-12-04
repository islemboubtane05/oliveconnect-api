package com.oliveconnect.platform.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateCapaciteRequest {
    @NotNull(message = "La capacité disponible est obligatoire")
    @Min(value = 0, message = "La capacité disponible doit être >= 0")
    private Double capaciteDisponible;
}
