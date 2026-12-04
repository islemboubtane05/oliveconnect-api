package com.oliveconnect.platform.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutCompte;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UtilisateurResponse {
    private String id;
    private String nomComplet;
    private String email;
    private Role role;
    private StatutCompte statutCompte;
    private Object profil;
}
