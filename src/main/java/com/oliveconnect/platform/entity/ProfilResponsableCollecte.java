
package com.oliveconnect.platform.entity;

import lombok.*;
import lombok.experimental.SuperBuilder;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "profils_responsables")
public class ProfilResponsableCollecte extends ProfilResponsable {

    private Integer demandesEnAttente;
}
