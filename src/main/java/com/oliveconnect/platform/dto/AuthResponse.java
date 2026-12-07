
package com.oliveconnect.platform.dto;

import com.oliveconnect.platform.entity.enums.TypeResponsable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthResponse {

    private String token;
    private String role;
    private String nomComplet;
    private TypeResponsable typeResponsable;
}
