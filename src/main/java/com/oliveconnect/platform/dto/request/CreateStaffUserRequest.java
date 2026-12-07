package com.oliveconnect.platform.dto.request;

import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.TypeResponsable;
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

    // [NOUVEAU] Spécialité métier (uniquement si role == RESPONSABLE).
    private TypeResponsable typeResponsable;

    // [NOUVEAU] Champs spécifiques selon le type de profil.
    private String region;
    private String zoneAffectee;
    private String nomPressoir;
    private String nomEntrepot;
    private String niveauAdmin;
}