package com.oliveconnect.platform.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VergerRequest {
    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    @NotBlank(message = "La zone est obligatoire")
    private String zone;

    @NotBlank(message = "La variété est obligatoire")
    private String variete;

    @NotNull(message = "La longitude est obligatoire")
    private Double longitude;

    @NotNull(message = "La latitude est obligatoire")
    private Double latitude;
}
