package com.oliveconnect.platform.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RejectDeclarationRequest {
    @NotBlank(message = "Le motif de rejet est obligatoire")
    private String motif;
}
