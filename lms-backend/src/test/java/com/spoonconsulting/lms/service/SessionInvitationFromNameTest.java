package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingSession;
import com.spoonconsulting.lms.repository.CountryRepository;
import com.spoonconsulting.lms.repository.RoomRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import com.spoonconsulting.lms.repository.TrainingSessionRepository;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Invitations envoyées au nom de l'application ("Spoon LMS") : expéditeur, organisateur du .ics, phrase de fin
@ExtendWith(MockitoExtension.class)
class SessionInvitationFromNameTest {

    private static final String FROM = "learning.team@gmail.com";

    @Mock private TrainingSessionRepository sessionRepository;
    @Mock private TrainingRepository trainingRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private RoomRepository roomRepository;
    @Mock private CountryRepository countryRepository;
    @Mock private ObjectProvider<JavaMailSender> mailSenderProvider;
    @Mock private JavaMailSender mailSender;

    // Le .ics : ORGANIZER;CN="Spoon LMS":mailto:…
    @Test
    void ics_organizerHasTheApplicationName() {
        SessionInvitationService.SessionInfo info = new SessionInvitationService.SessionInfo(
                5L, "Salesforce Flow Automation", LocalDate.of(2027, 1, 5), LocalDate.of(2027, 1, 5), "");

        String ics = SessionInvitationService.buildIcs(info, "Jean Randria", "jean@spoon.com",
                "Spoon LMS", FROM, SessionInvitationService.REQUEST, Instant.parse("2026-12-05T10:00:00Z"));

        assertTrue(ics.contains("ORGANIZER;CN=\"Spoon LMS\":mailto:" + FROM + "\r\n"));
    }

    // L'email : expéditeur "Spoon LMS <adresse>", et la phrase "Please do not reply" en bas du texte
    @Test
    void email_isSentAsTheApplication_withTheNoReplySentence() throws Exception {
        SessionInvitationService service = new SessionInvitationService(sessionRepository, trainingRepository,
                trainerRepository, roomRepository, countryRepository, mailSenderProvider, true, FROM, "Spoon LMS");
        TrainingSession session = new TrainingSession();
        session.setId(5L);
        session.setTrainingId(1L);
        session.setStartDate(LocalDate.of(2027, 1, 5));
        session.setEndDate(LocalDate.of(2027, 1, 5));
        session.getTrainerIds().add(7L);
        when(sessionRepository.findById(5L)).thenReturn(Optional.of(session));
        Training training = new Training();
        training.setTitle("Salesforce Flow Automation");
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(training));
        Trainer trainer = new Trainer();
        trainer.setFirstName("Jean");
        trainer.setLastName("Randria");
        trainer.setEmail("jean@spoon.com");
        when(trainerRepository.findById(7L)).thenReturn(Optional.of(trainer));
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenAnswer(call -> new MimeMessage((jakarta.mail.Session) null));

        service.invite(5L);

        ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(sent.capture());
        MimeMessage message = sent.getValue();

        InternetAddress sender = (InternetAddress) message.getFrom()[0];
        assertEquals("Spoon LMS", sender.getPersonal());
        assertEquals(FROM, sender.getAddress());

        // multipart/mixed → multipart/alternative → 1re partie : le texte
        Multipart mixed = (Multipart) message.getContent();
        Multipart alternative = (Multipart) mixed.getBodyPart(0).getContent();
        BodyPart text = alternative.getBodyPart(0);
        assertTrue(((String) text.getContent())
                .contains("This is an automatic message from Spoon LMS. Please do not reply."));
    }
}
