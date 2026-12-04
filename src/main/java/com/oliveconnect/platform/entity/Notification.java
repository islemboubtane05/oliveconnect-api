package com.oliveconnect.platform.entity;

import com.oliveconnect.platform.entity.enums.TypeNotification;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "notifications")
@CompoundIndex(name = "dest_lue_date_idx", def = "{'destinataireId': 1, 'lue': 1, 'dateCreation': -1}")
public class Notification {

    @Id
    private String id;

    private String destinataireId;
    private TypeNotification type;
    private String message;
    private String refType;
    private String refId;
    private boolean lue;
    private Instant dateCreation;
}
