package com.oliveconnect.platform.dto.request;

import com.oliveconnect.platform.entity.enums.TypeDeclaration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.Instant;

@Data
public class DeclarationRequest {
    @NotBlank(message = "Le verger est obligatoire")
    private String vergerId;

    @NotNull(message = "Le type de déclaration est obligatoire")
    private TypeDeclaration type;

    @NotNull(message = "La quantité estimée est obligatoire")
    @Positive(message = "La quantité estimée doit être positive")
    private Double quantiteEstimee;

    private Instant datePrevue;
}
