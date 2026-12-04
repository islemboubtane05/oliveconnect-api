package com.oliveconnect.platform.dto.response;

import com.oliveconnect.platform.entity.enums.TypeNotification;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private String id;
    private String destinataireId;
    private TypeNotification type;
    private String message;
    private String refType;
    private String refId;
    private boolean lue;
    private Instant dateCreation;
}
