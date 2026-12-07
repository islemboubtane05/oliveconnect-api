
package com.oliveconnect.platform.entity;

import com.oliveconnect.platform.entity.enums.TypeResponsable;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "profils_responsables")
@CompoundIndex(
        name = "type_zone_idx",
        def = "{'typeResponsable': 1, 'zoneAffectee': 1}"
)
public abstract class ProfilResponsable {

    @Id
    private String id;

    @Indexed(unique = true)
    private String utilisateurId;

    private TypeResponsable typeResponsable;

    private String zoneAffectee;
}
