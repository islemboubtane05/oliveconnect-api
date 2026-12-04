package com.oliveconnect.platform.service;

import com.oliveconnect.platform.dto.request.ReceptionRequest;
import com.oliveconnect.platform.dto.response.ReceptionResponse;
import com.oliveconnect.platform.entity.ProfilResponsable;
import com.oliveconnect.platform.entity.ReceptionPressoir;
import com.oliveconnect.platform.entity.Tournee;
import com.oliveconnect.platform.entity.enums.QualiteReception;
import com.oliveconnect.platform.entity.enums.Role;
import com.oliveconnect.platform.entity.enums.StatutTournee;
import com.oliveconnect.platform.exception.ConflictException;
import com.oliveconnect.platform.repository.ProfilResponsableRepository;
import com.oliveconnect.platform.repository.ReceptionPressoirRepository;
import com.oliveconnect.platform.repository.TourneeRepository;
import com.oliveconnect.platform.security.CurrentUserService;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PressoirServiceTest {

    private final ReceptionPressoirRepository receptionRepo = mock(ReceptionPressoirRepository.class);
    private final TourneeRepository tourneeRepo = mock(TourneeRepository.class);
    private final ProfilResponsableRepository profilRepo = mock(ProfilResponsableRepository.class);
    private final CurrentUserService currentUser = mock(CurrentUserService.class);
    private final MongoTemplate mongoTemplate = mock(MongoTemplate.class);

    private final PressoirService service = new PressoirService(
            receptionRepo, tourneeRepo, profilRepo, currentUser, mongoTemplate);

    @Test
    void createReception_valid_reducesCapacityAndSavesReception() {
        when(tourneeRepo.findById("T1")).thenReturn(Optional.of(Tournee.builder()
                .id("T1")
                .statut(StatutTournee.TERMINEE)
                .vergerConcerne(Tournee.VergerConcerneSnapshot.builder().id("V1").nom("El Baraka").build())
                .build()));
        when(receptionRepo.existsByTourneeId("T1")).thenReturn(false);
        when(currentUser.getResponsableProfile()).thenReturn(ProfilResponsable.builder()
                .id("RESP_PRE_01")
                .role(Role.RESPONSABLE_PRESSOIR)
                .capaciteDisponible(5000.0)
                .build());
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(ProfilResponsable.class)))
                .thenReturn(ProfilResponsable.builder().id("RESP_PRE_01").capaciteDisponible(3800.0).build());
        when(receptionRepo.save(any())).thenAnswer(inv -> {
            ReceptionPressoir r = inv.getArgument(0);
            r.setId("REC_1");
            return r;
        });

        ReceptionRequest req = new ReceptionRequest();
        req.setTourneeId("T1");
        req.setPoidsTotalKg(1200.0);
        req.setQualite(QualiteReception.EXTRA_VIRGIN);

        ReceptionResponse res = service.createReception(req);
        assertEquals("REC_1", res.getId());
        assertEquals(1200.0, res.getPoidsTotalKg());
    }

    @Test
    void createReception_weightAboveCapacity_throwsConflict409() {
        when(tourneeRepo.findById("T1")).thenReturn(Optional.of(
                Tournee.builder().id("T1").statut(StatutTournee.EN_COURS).build()));
        when(receptionRepo.existsByTourneeId("T1")).thenReturn(false);
        when(currentUser.getResponsableProfile()).thenReturn(
                ProfilResponsable.builder().id("RESP_PRE_01").capaciteDisponible(500.0).build());
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(ProfilResponsable.class)))
                .thenReturn(null);

        ReceptionRequest req = new ReceptionRequest();
        req.setTourneeId("T1");
        req.setPoidsTotalKg(1200.0);
        req.setQualite(QualiteReception.EXTRA_VIRGIN);

        assertThrows(ConflictException.class, () -> service.createReception(req));
    }

    @Test
    void createReception_duplicateTournee_throwsConflict409() {
        when(tourneeRepo.findById("T1")).thenReturn(Optional.of(
                Tournee.builder().id("T1").statut(StatutTournee.TERMINEE).build()));
        when(receptionRepo.existsByTourneeId("T1")).thenReturn(true);

        ReceptionRequest req = new ReceptionRequest();
        req.setTourneeId("T1");
        req.setPoidsTotalKg(500.0);
        req.setQualite(QualiteReception.VIRGIN);

        assertThrows(ConflictException.class, () -> service.createReception(req));
    }
}
