package com.oliveconnect.platform.entity;

import com.oliveconnect.platform.entity.enums.QualiteReception;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "receptions_pressoir")
public class ReceptionPressoir {

    @Id
    private String id;

    @Indexed(unique = true)
    private String tourneeId;

    private String vergerNom;
    private Double poidsTotalKg;
    private QualiteReception qualite;

    @Indexed
    private Instant dateReception;
}
