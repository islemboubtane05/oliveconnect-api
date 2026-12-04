package com.oliveconnect.platform.dto.request;

import com.oliveconnect.platform.entity.enums.StatutRessource;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateRessourceStatutRequest {
    @NotNull(message = "Le statut est obligatoire")
    private StatutRessource statut;
}
