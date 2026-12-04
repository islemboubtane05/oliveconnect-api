package com.oliveconnect.platform.dto.request;

import com.oliveconnect.platform.entity.enums.TypeRessource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RessourceRequest {
    @NotNull(message = "Le type de ressource est obligatoire")
    private TypeRessource type;

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    private Double capacite;
    private String nomEntrepot;
}
