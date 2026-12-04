package com.oliveconnect.platform.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class TourneeAvancementRequest {
    @NotNull(message = "La quantité récoltée est obligatoire")
    @Positive(message = "La quantité récoltée doit être positive")
    private Double quantiteRecolteeKg;
}
