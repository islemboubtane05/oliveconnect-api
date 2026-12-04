package com.oliveconnect.platform.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Représente un utilisateur dans la base de données.
 * Le champ 'role' permet de différencier les droits (AGRICULTEUR, ADMIN, etc.).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "utilisateurs")
public class Utilisateur {

    @Id
    private String id;

    @Indexed(unique = true) // L'email est unique et indexé pour des connexions rapides
    private String email;

    private String motDePasse; // Stocké sous forme hachée (BCrypt)
    private String nomComplet;

    // Exemples : ROLE_AGRICULTEUR, ROLE_RESPONSABLE_COLLECTE, ROLE_ADMIN
    private String role;
}