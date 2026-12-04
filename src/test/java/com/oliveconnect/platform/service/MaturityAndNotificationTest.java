package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.MaturiteReportRequest;
import com.oliveconnect.platform.dto.response.VergerResponse;
import com.oliveconnect.platform.entity.Notification;
import com.oliveconnect.platform.entity.Verger;
import com.oliveconnect.platform.entity.enums.IndiceMaturite;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutRecolte;
import com.oliveconnect.platform.entity.enums.TypeNotification;
import com.oliveconnect.platform.exception.ForbiddenException;
import com.oliveconnect.platform.model.Utilisateur;
import com.oliveconnect.platform.repository.DeclarationCollecteRepository;
import com.oliveconnect.platform.repository.NotificationRepository;
import com.oliveconnect.platform.repository.ProfilAgriculteurRepository;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.repository.VergerRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MaturityAndNotificationTest {

    @Test
    void reportMaturite_optimale_flipsStatutAndNotifiesRc() {
        VergerRepository vergerRepo = mock(VergerRepository.class);
        DeclarationCollecteRepository declRepo = mock(DeclarationCollecteRepository.class);
        CurrentUserService currentUser = mock(CurrentUserService.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        NotificationService notifService = mock(NotificationService.class);
        VergerService vergerService = new VergerService(vergerRepo, declRepo, currentUser, mongoTemplate, notifService);

        when(currentUser.getCurrentUtilisateur()).thenReturn(
                Utilisateur.builder().id("U1").role(Role.AGRICULTEUR).build());
        when(currentUser.getAgriculteurId()).thenReturn("AGRI_001");

        Verger v = Verger.builder()
                .id("V2")
                .nom("Verger Ennasr")
                .zone("Sfax Sud")
                .agriculteurId("AGRI_001")
                .statutRecolte(StatutRecolte.EN_PRODUCTION)
                .build();
        when(vergerRepo.findById("V2")).thenReturn(Optional.of(v));
        when(vergerRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        MaturiteReportRequest req = new MaturiteReportRequest();
        req.setIndice(IndiceMaturite.OPTIMALE);
        req.setProbleme("Branche cassée");

        VergerResponse res = vergerService.reportMaturite("V2", req);
        assertEquals(StatutRecolte.PRET_A_RECOLTER, res.getStatutRecolte());
        verify(notifService).notifyZoneResponsablesCollecte(
                eq("Sfax Sud"),
                eq(TypeNotification.MATURITE_SIGNALEE),
                contains("Branche cassée"),
                eq("VERGER"),
                eq("V2")
        );
    }

    @Test
    void markAsRead_otherUsersNotification_throwsForbidden403() {
        NotificationRepository notifRepo = mock(NotificationRepository.class);
        ProfilResponsableRepository rcRepo = mock(ProfilResponsableRepository.class);
        ProfilAgriculteurRepository agriRepo = mock(ProfilAgriculteurRepository.class);
        CurrentUserService currentUser = mock(CurrentUserService.class);
        NotificationService service = new NotificationService(notifRepo, rcRepo, agriRepo, currentUser);

        when(currentUser.getCurrentUserId()).thenReturn("USR_2");
        when(notifRepo.findById("N1")).thenReturn(Optional.of(
                Notification.builder().id("N1").destinataireId("USR_1").lue(false).build()));

        assertThrows(ForbiddenException.class, () -> service.markAsRead("N1"));
    }
}
