package com.oliveconnect.platform.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
public class TourneeRequest {
    @NotNull(message = "La date de début est obligatoire")
    private Instant dateDebut;

    @NotBlank(message = "Le verger est obligatoire")
    private String vergerId;

    @NotBlank(message = "Le chef d'équipe est obligatoire")
    private String chefEquipeId;

    @NotEmpty(message = "Au moins une ressource est obligatoire")
    private List<String> ressourceIds;

    private List<String> declarationIds;
}
