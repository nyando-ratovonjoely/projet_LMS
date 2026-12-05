package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.Room;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingSession;
import com.spoonconsulting.lms.repository.CountryRepository;
import com.spoonconsulting.lms.repository.RoomRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import com.spoonconsulting.lms.repository.TrainingSessionRepository;
import jakarta.mail.Address;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// Invitations de calendrier : le fichier .ics, les destinataires des 4 cas, l'interrupteur, et les erreurs d'envoi
// (JavaMailSender simulé : aucun email ne part vraiment)
@ExtendWith(MockitoExtension.class)
class SessionInvitationServiceTest {

    private static final String FROM = "learning@spoon.com";
    private static final Instant NOW = Instant.parse("2026-12-05T10:15:00Z");

    @Mock private TrainingSessionRepository sessionRepository;
    @Mock private TrainingRepository trainingRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private RoomRepository roomRepository;
    @Mock private CountryRepository countryRepository;
    @Mock private ObjectProvider<JavaMailSender> mailSenderProvider;
    @Mock private JavaMailSender mailSender;

    private SessionInvitationService service;

    @BeforeEach
    void setUp() {
        service = service(true);
        lenient().when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        lenient().when(mailSender.createMimeMessage()).thenAnswer(call -> new MimeMessage((jakarta.mail.Session) null));
    }

    private SessionInvitationService service(boolean enabled) {
        return new SessionInvitationService(sessionRepository, trainingRepository, trainerRepository,
                roomRepository, countryRepository, mailSenderProvider, enabled, FROM);
    }

    // ---------- OUTILS ----------

    // Session 5 de la formation 1, du 5 au 6 janvier 2027, salle 3 (pays 4), avec ces formateurs
    private void givenSession(Long... trainerIds) {
        TrainingSession session = new TrainingSession();
        session.setId(5L);
        session.setTrainingId(1L);
        session.setStartDate(LocalDate.of(2027, 1, 5));
        session.setEndDate(LocalDate.of(2027, 1, 6));
        session.setRoomId(3L);
        session.setCountryId(4L);
        session.getTrainerIds().addAll(List.of(trainerIds));
        lenient().when(sessionRepository.findById(5L)).thenReturn(Optional.of(session));

        Training training = new Training();
        training.setTitle("Salesforce Flow Automation");
        lenient().when(trainingRepository.findById(1L)).thenReturn(Optional.of(training));
        Room room = mock(Room.class);
        lenient().when(room.getName()).thenReturn("Antananarivo Meeting Room");
        lenient().when(roomRepository.findById(3L)).thenReturn(Optional.of(room));
        Country country = mock(Country.class);
        lenient().when(country.getName()).thenReturn("Madagascar");
        lenient().when(countryRepository.findById(4L)).thenReturn(Optional.of(country));

        for (Long trainerId : trainerIds) {
            Trainer trainer = new Trainer();
            trainer.setId(trainerId);
            trainer.setFirstName("Trainer" + trainerId);
            trainer.setLastName("Test");
            trainer.setEmail("trainer" + trainerId + "@spoon.com");
            lenient().when(trainerRepository.findById(trainerId)).thenReturn(Optional.of(trainer));
        }
    }

    // Les destinataires des emails envoyés, dans l'ordre
    private List<String> sentTo(int expectedCount) throws Exception {
        ArgumentCaptor<MimeMessage> messages = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(expectedCount)).send(messages.capture());
        List<String> recipients = new ArrayList<>();
        for (MimeMessage message : messages.getAllValues()) {
            for (Address address : message.getAllRecipients()) {
                recipients.add(address.toString());
            }
        }
        return recipients;
    }

    private static SessionInvitationService.SessionInfo info(LocalDate start, LocalDate end, String location) {
        return new SessionInvitationService.SessionInfo(5L, "Salesforce Flow Automation", start, end, location);
    }

    // ---------- LE FICHIER .ics ----------

    // Invitation : UID de la session, journée entière avec fin + 1 jour, METHOD:REQUEST, fins de ligne CRLF
    @Test
    void ics_request_hasUidDatesAndMethod() {
        String ics = SessionInvitationService.buildIcs(
                info(LocalDate.of(2027, 1, 5), LocalDate.of(2027, 1, 6), "Room A, Madagascar"),
                "Jean Randria", "jean@spoon.com", FROM, SessionInvitationService.REQUEST, NOW);

        assertTrue(ics.contains("METHOD:REQUEST\r\n"));
        assertTrue(ics.contains("UID:session-5@spoon-lms\r\n"));
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20270105\r\n"));
        assertTrue(ics.contains("DTEND;VALUE=DATE:20270107\r\n"));   // fin (6 janvier) + 1 jour
        assertTrue(ics.contains("DTSTAMP:20261205T101500Z\r\n"));
        assertTrue(ics.contains("STATUS:CONFIRMED\r\n"));
        assertTrue(ics.contains("ORGANIZER:mailto:" + FROM + "\r\n"));
        assertTrue(ics.contains("mailto:jean@spoon.com"));
        assertFalse(ics.replace("\r\n", "").contains("\n"));          // aucune fin de ligne sans CR
    }

    // Annulation : même UID, METHOD:CANCEL et STATUS:CANCELLED
    @Test
    void ics_cancel_hasSameUidAndCancelledStatus() {
        String ics = SessionInvitationService.buildIcs(
                info(LocalDate.of(2027, 1, 5), LocalDate.of(2027, 1, 6), ""),
                "Jean Randria", "jean@spoon.com", FROM, SessionInvitationService.CANCEL, NOW);

        assertTrue(ics.contains("METHOD:CANCEL\r\n"));
        assertTrue(ics.contains("STATUS:CANCELLED\r\n"));
        assertTrue(ics.contains("UID:session-5@spoon-lms\r\n"));
    }

    // Session d'un jour : DTEND = le lendemain ; la virgule du lieu est échappée
    @Test
    void ics_oneDaySession_andEscapedLocation() {
        String ics = SessionInvitationService.buildIcs(
                info(LocalDate.of(2027, 1, 5), LocalDate.of(2027, 1, 5), "Room A, Madagascar"),
                "Jean Randria", "jean@spoon.com", FROM, SessionInvitationService.REQUEST, NOW);

        assertTrue(ics.contains("DTEND;VALUE=DATE:20270106\r\n"));
        assertTrue(ics.contains("LOCATION:Room A\\, Madagascar\r\n"));
    }

    // ---------- LES FORMATEURS AJOUTÉS ----------

    @Test
    void addedTrainers_noneOneOrOnlyRemoved() {
        assertEquals(List.of(), SessionInvitationService.addedTrainerIds(Set.of(1L, 2L), List.of(1L, 2L)));   // aucun ajout
        assertEquals(List.of(3L), SessionInvitationService.addedTrainerIds(Set.of(1L), List.of(1L, 3L)));     // un ajout
        assertEquals(List.of(), SessionInvitationService.addedTrainerIds(Set.of(1L, 2L), List.of(1L)));       // un retrait seulement
    }

    // ---------- LES DESTINATAIRES DES 4 CAS ----------

    // Création (et replanification) : tous les formateurs de la session
    @Test
    void invite_sendsToAllTrainers() throws Exception {
        givenSession(1L, 2L);

        service.invite(5L);

        assertEquals(List.of("trainer1@spoon.com", "trainer2@spoon.com"), sentTo(2));
    }

    // Modification : seulement le formateur ajouté
    @Test
    void inviteAdded_sendsOnlyToTheNewTrainer() throws Exception {
        givenSession(1L, 2L);

        service.inviteAdded(5L, Set.of(1L));

        assertEquals(List.of("trainer2@spoon.com"), sentTo(1));
    }

    // Modification sans ajout (retrait seulement, ou autres champs) : aucun email
    @Test
    void inviteAdded_withoutNewTrainer_sendsNothing() {
        givenSession(1L);

        service.inviteAdded(5L, Set.of(1L, 2L));

        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    // Annulation : tous les formateurs, avec un sujet "Cancelled"
    @Test
    void cancel_sendsToAllTrainers() throws Exception {
        givenSession(1L, 2L);

        service.cancel(5L, "Trainer unavailable");

        ArgumentCaptor<MimeMessage> messages = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(2)).send(messages.capture());
        assertTrue(messages.getValue().getSubject().startsWith("Cancelled: Training – Salesforce Flow Automation"));
    }

    // ---------- INTERRUPTEUR ET ERREURS ----------

    // lms.mail.enabled = false : rien n'est lu, rien n'est envoyé
    @Test
    void disabled_sendsNothing() {
        SessionInvitationService disabled = service(false);

        disabled.invite(5L);
        disabled.inviteAdded(5L, Set.of());
        disabled.cancel(5L, "Reason");

        verifyNoInteractions(sessionRepository, mailSender);
    }

    // Une erreur d'envoi ne lance aucune exception, et les autres formateurs reçoivent quand même l'email
    @Test
    void sendError_doesNotBlockTheOperation() throws Exception {
        givenSession(1L, 2L);
        doThrow(new MailSendException("SMTP server down"))
                .doNothing()
                .when(mailSender).send(any(MimeMessage.class));

        assertDoesNotThrow(() -> service.invite(5L));
        verify(mailSender, times(2)).send(any(MimeMessage.class));
    }

    // Activé mais sans serveur SMTP configuré : aucune exception, rien n'est envoyé
    @Test
    void noSmtpConfigured_sendsNothing() {
        givenSession(1L);
        when(mailSenderProvider.getIfAvailable()).thenReturn(null);

        assertDoesNotThrow(() -> service.invite(5L));
        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
