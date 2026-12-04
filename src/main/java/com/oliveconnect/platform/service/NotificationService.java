package com.oliveconnect.platform.service;

import com.oliveconnect.platform.entity.Notification;
import com.oliveconnect.platform.entity.ProfilAgriculteur;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.TypeNotification;
import com.oliveconnect.platform.repository.NotificationRepository;
import com.oliveconnect.platform.repository.ProfilAgriculteurRepository;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ProfilResponsableRepository profilResponsableRepository;
    private final ProfilAgriculteurRepository profilAgriculteurRepository;

    public void notifyUser(String destinataireUserId, TypeNotification type, String message, String refType, String refId) {
        if (destinataireUserId == null || destinataireUserId.isBlank()) {
            return;
        }
        Notification notification = Notification.builder()
                .destinataireId(destinataireUserId)
                .type(type)
                .message(message)
                .refType(refType)
                .refId(refId)
                .lue(false)
                .dateCreation(Instant.now())
                .build();
        notificationRepository.save(notification);
    }

    public void notifyAgriculteur(String agriculteurId, TypeNotification type, String message, String refType, String refId) {
        profilAgriculteurRepository.findById(agriculteurId)
                .map(ProfilAgriculteur::getUtilisateurId)
                .ifPresent(userId -> notifyUser(userId, type, message, refType, refId));
    }

    public void notifyZoneResponsablesCollecte(String zone, TypeNotification type, String message, String refType, String refId) {
        List<ProfilResponsable> rcs = profilResponsableRepository.findByRoleAndZoneAffectee(Role.RESPONSABLE_COLLECTE, zone);
        for (ProfilResponsable rc : rcs) {
            notifyUser(rc.getUtilisateurId(), type, message, refType, refId);
        }
    }
}
