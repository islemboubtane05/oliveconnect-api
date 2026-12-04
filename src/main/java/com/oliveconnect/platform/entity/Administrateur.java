package com.oliveconnect.platform.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "administrateurs")
public class Administrateur {

    @Id
    private String id;

    @Indexed(unique = true)
    private String utilisateurId;

    private String niveauAdmin;
    private List<String> permissions;
}
