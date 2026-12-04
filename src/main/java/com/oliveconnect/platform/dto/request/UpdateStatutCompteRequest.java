package com.oliveconnect.platform.dto.request;

import com.oliveconnect.platform.entity.enums.StatutCompte;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateStatutCompteRequest {
    @NotNull(message = "Le statut est obligatoire")
    private StatutCompte statutCompte;
}
