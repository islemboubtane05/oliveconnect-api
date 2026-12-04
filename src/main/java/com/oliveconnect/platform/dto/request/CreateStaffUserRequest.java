package com.oliveconnect.platform.dto.request;

import com.oliveconnect.platform.entity.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateStaffUserRequest {
    @NotBlank(message = "Le nom complet est obligatoire")
    private String nomComplet;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format d'email invalide")
    private String email;

    @NotBlank(message = "Le mot de passe est obligatoire")
    private String motDePasse;

    @NotNull(message = "Le rôle est obligatoire")
    private Role role;

    // Role-specific optional profile fields
    private String region;
    private String zoneAffectee;
    private String pressoirId;
    private Double capaciteDisponible;
    private String niveauAdmin;
}
