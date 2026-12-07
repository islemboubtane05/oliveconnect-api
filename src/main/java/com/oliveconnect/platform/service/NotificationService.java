package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.response.NotificationResponse;
import com.oliveconnect.platform.entity.Notification;
import com.oliveconnect.platform.entity.ProfilAgriculteur;
import com.oliveconnect.platform.entity.ProfilResponsableCollecte; // [CHANGEMENT] Import de la sous-classe
import com.oliveconnect.platform.entity.enums.TypeNotification;
import com.oliveconnect.platform.entity.enums.TypeResponsable; // [CHANGEMENT] Import de l'enum
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.exception.ResourceNotFoundException;
import com.oliveconnect.platform.repository.NotificationRepository;
import com.oliveconnect.platform.repository.ProfilAgriculteurRepository;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ProfilResponsableRepository profilResponsableRepository;
    private final ProfilAgriculteurRepository profilAgriculteurRepository;
    private final CurrentUserService currentUserService;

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
        // [CORRECTION] On déclare la liste avec le type exact retourné par la méthode (ProfilResponsableCollecte)
        // pour éviter l'erreur "Incompatible types".
        List<ProfilResponsableCollecte> rcs = profilResponsableRepository
                .findByTypeResponsableAndZoneAffectee(
                        TypeResponsable.RESPONSABLE_COLLECTE,
                        zone,
                        ProfilResponsableCollecte.class
                );

        for (ProfilResponsableCollecte rc : rcs) {
            notifyUser(rc.getUtilisateurId(), type, message, refType, refId);
        }
    }

    public Page<NotificationResponse> listOwn(Boolean lue, int page, int size) {
        String userId = currentUserService.getCurrentUserId();
        PageRequest pageable = PageRequest.of(page, size);
        Page<Notification> result = lue == null
                ? notificationRepository.findByDestinataireIdOrderByDateCreationDesc(userId, pageable)
                : notificationRepository.findByDestinataireIdAndLueOrderByDateCreationDesc(userId, lue, pageable);
        return result.map(this::toResponse);
    }

    public NotificationResponse markAsRead(String id) {
        String userId = currentUserService.getCurrentUserId();
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable: " + id));
        if (!userId.equals(notification.getDestinataireId())) {
            throw new ForbiddenException("Cette notification ne vous appartient pas.");
        }
        notification.setLue(true);
        return toResponse(notificationRepository.save(notification));
    }

    public void markAllAsRead() {
        String userId = currentUserService.getCurrentUserId();
        List<Notification> unread = notificationRepository.findByDestinataireIdAndLueFalse(userId);
        unread.forEach(n -> n.setLue(true));
        notificationRepository.saveAll(unread);
    }

    private NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .destinataireId(n.getDestinataireId())
                .type(n.getType())
                .message(n.getMessage())
                .refType(n.getRefType())
                .refId(n.getRefId())
                .lue(n.isLue())
                .dateCreation(n.getDateCreation())
                .build();
    }
}