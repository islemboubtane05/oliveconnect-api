package com.oliveconnect.platform.entity.enums;

public enum TypeNotification {
    // [CHANGEMENT] Valeurs alignées avec les services (TourneeService, DeclarationService, etc.)
    NOUVELLE_DECLARATION,           // Agriculteur -> Resp Collecte
    MATURITE_SIGNALEE,              // Agriculteur -> Resp Collecte (signalement)

    DECLARATION_VALIDEE,            // Resp Collecte -> Agriculteur
    DECLARATION_REJETEE,            // Resp Collecte -> Agriculteur

    TOURNEE_PLANIFIEE,              // Resp Collecte -> Agriculteur (via Chef Equipe)
    TOURNEE_MODIFIEE,               // Resp Collecte -> Agriculteur
    TOURNEE_ANNULEE,                // Resp Collecte -> Agriculteur

    NOUVELLE_TOURNEE_CHEF_EQUIPE,   // Resp Collecte -> Chef Equipe
    DEMANDE_VERIF_RESOURCES_LOGISTIQUE, // Resp Collecte -> Resp Logistique
    DISPO_CONFIRMEE_RESP_COLLECTE,  // Resp Logistique -> Resp Collecte
    VERIF_DISPO_PRESSOIR,           // Chef Equipe -> Resp Pressoir
    PRESSOIR_PRET_CHEF_EQUIPE       // Resp Pressoir -> Chef Equipe
}