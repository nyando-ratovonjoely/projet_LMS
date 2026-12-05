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
import jakarta.activation.DataHandler;
import jakarta.mail.Message;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// Invitations de calendrier (.ics) envoyées par email aux formateurs d'une session.
// Appelée par TrainingSessionController APRÈS l'enregistrement (la transaction du service est déjà validée) :
//   création → invite ; formateur ajouté → inviteAdded ; annulation → cancel ; replanification → invite.
// Un email ne bloque JAMAIS une opération : toute erreur est seulement écrite dans le journal.
@Service
public class SessionInvitationService {

    private static final Logger log = LoggerFactory.getLogger(SessionInvitationService.class);

    static final String REQUEST = "REQUEST";
    static final String CANCEL = "CANCEL";

    private static final DateTimeFormatter ICS_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter ICS_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
    private static final DateTimeFormatter TEXT_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final TrainingSessionRepository sessionRepository;
    private final TrainingRepository trainingRepository;
    private final TrainerRepository trainerRepository;
    private final RoomRepository roomRepository;
    private final CountryRepository countryRepository;
    // Sans SMTP configuré, Spring ne crée pas JavaMailSender : ObjectProvider permet quand même de démarrer
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean enabled;
    private final String from;
    // Nom affiché de l'expéditeur et de l'organisateur (ex : "Spoon LMS") ; vide = l'adresse seule
    private final String fromName;

    // Sans nom d'expéditeur (l'adresse seule)
    public SessionInvitationService(TrainingSessionRepository sessionRepository,
                                    TrainingRepository trainingRepository,
                                    TrainerRepository trainerRepository,
                                    RoomRepository roomRepository,
                                    CountryRepository countryRepository,
                                    ObjectProvider<JavaMailSender> mailSenderProvider,
                                    boolean enabled,
                                    String from) {
        this(sessionRepository, trainingRepository, trainerRepository, roomRepository, countryRepository,
                mailSenderProvider, enabled, from, "");
    }

    // Constructeur utilisé par Spring : les réglages viennent de application.yaml / config/mail.yaml
    @Autowired
    public SessionInvitationService(TrainingSessionRepository sessionRepository,
                                    TrainingRepository trainingRepository,
                                    TrainerRepository trainerRepository,
                                    RoomRepository roomRepository,
                                    CountryRepository countryRepository,
                                    ObjectProvider<JavaMailSender> mailSenderProvider,
                                    @Value("${lms.mail.enabled}") boolean enabled,
                                    @Value("${lms.mail.from}") String from,
                                    @Value("${lms.mail.from-name}") String fromName) {
        this.sessionRepository = sessionRepository;
        this.trainingRepository = trainingRepository;
        this.trainerRepository = trainerRepository;
        this.roomRepository = roomRepository;
        this.countryRepository = countryRepository;
        this.mailSenderProvider = mailSenderProvider;
        this.enabled = enabled;
        this.from = from;
        this.fromName = fromName == null ? "" : fromName.trim();
    }

    // Les informations d'une session utiles à l'invitation
    record SessionInfo(Long sessionId, String trainingTitle, LocalDate startDate, LocalDate endDate, String location) {
    }

    // ---------- LES 4 CAS (appelés par le contrôleur) ----------

    // Formateurs actuels d'une session (lus AVANT une modification, pour savoir ensuite qui a été ajouté)
    @Transactional(readOnly = true)
    public Set<Long> currentTrainerIds(Long sessionId) {
        try {
            return sessionRepository.findById(sessionId)
                    .map(session -> (Set<Long>) new HashSet<>(session.getTrainerIds()))
                    .orElse(new HashSet<>());
        } catch (RuntimeException e) {
            log.error("Session invitation: cannot read the trainers of session {}", sessionId, e);
            return new HashSet<>();
        }
    }

    // Création ou replanification : invitation à tous les formateurs de la session
    @Transactional(readOnly = true)
    public void invite(Long sessionId) {
        if (!enabled) {
            return;
        }
        try {
            TrainingSession session = sessionRepository.findById(sessionId).orElseThrow();
            sendToTrainers(session, new ArrayList<>(session.getTrainerIds()), REQUEST, null);
        } catch (RuntimeException e) {
            log.error("Session invitation: cannot send the invitations of session {}", sessionId, e);
        }
    }

    // Modification : invitation seulement aux formateurs AJOUTÉS (ni aux formateurs gardés, ni aux retirés)
    @Transactional(readOnly = true)
    public void inviteAdded(Long sessionId, Set<Long> previousTrainerIds) {
        if (!enabled) {
            return;
        }
        try {
            TrainingSession session = sessionRepository.findById(sessionId).orElseThrow();
            List<Long> added = addedTrainerIds(previousTrainerIds, session.getTrainerIds());
            sendToTrainers(session, added, REQUEST, null);
        } catch (RuntimeException e) {
            log.error("Session invitation: cannot send the invitations of session {}", sessionId, e);
        }
    }

    // Annulation : annulation de l'événement pour tous les formateurs (même UID : il disparaît de l'agenda)
    @Transactional(readOnly = true)
    public void cancel(Long sessionId, String reason) {
        if (!enabled) {
            return;
        }
        try {
            TrainingSession session = sessionRepository.findById(sessionId).orElseThrow();
            sendToTrainers(session, new ArrayList<>(session.getTrainerIds()), CANCEL, reason);
        } catch (RuntimeException e) {
            log.error("Session invitation: cannot send the cancellations of session {}", sessionId, e);
        }
    }

    // Règle : les formateurs ajoutés = ceux d'après qui n'étaient pas là avant (dans l'ordre de la session)
    static List<Long> addedTrainerIds(Set<Long> previousTrainerIds, Collection<Long> currentTrainerIds) {
        List<Long> added = new ArrayList<>();
        for (Long trainerId : currentTrainerIds) {
            if (previousTrainerIds == null || !previousTrainerIds.contains(trainerId)) {
                added.add(trainerId);
            }
        }
        return added;
    }

    // ---------- ENVOI ----------

    // Un email par formateur ; une erreur sur l'un n'empêche pas d'envoyer aux autres
    private void sendToTrainers(TrainingSession session, List<Long> trainerIds, String method, String reason) {
        if (trainerIds.isEmpty()) {
            return;
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("Session invitation: lms.mail.enabled is true but no SMTP server is configured (config/mail.yaml)");
            return;
        }
        SessionInfo info = infoOf(session);
        for (Long trainerId : trainerIds) {
            try {
                Trainer trainer = trainerRepository.findById(trainerId).orElseThrow();
                mailSender.send(buildMessage(mailSender, info, trainer, method, reason));
                log.info("Session invitation: {} sent to {} (session {})", method, trainer.getEmail(), info.sessionId());
            } catch (Exception e) {
                log.error("Session invitation: cannot send {} to trainer {} (session {})",
                        method, trainerId, info.sessionId(), e);
            }
        }
    }

    // Lieu : la salle et le pays (présentiel, hybride), sinon le lien de réunion (virtuel)
    private SessionInfo infoOf(TrainingSession session) {
        String title = trainingRepository.findById(session.getTrainingId()).map(Training::getTitle).orElse("Training");
        String location = session.getMeetingLink() != null ? session.getMeetingLink() : "";
        if (session.getRoomId() != null) {
            String room = roomRepository.findById(session.getRoomId()).map(Room::getName).orElse("");
            String country = session.getCountryId() == null ? ""
                    : countryRepository.findById(session.getCountryId()).map(Country::getName).orElse("");
            location = country.isEmpty() ? room : room + ", " + country;
        }
        return new SessionInfo(session.getId(), title, session.getStartDate(), session.getEndDate(), location);
    }

    // L'email : un court texte + la partie text/calendar (boutons Accepter / Refuser) + la pièce jointe invite.ics
    private MimeMessage buildMessage(JavaMailSender mailSender, SessionInfo info, Trainer trainer,
                                     String method, String reason) throws Exception {
        Instant now = Instant.now();
        String ics = buildIcs(info, trainer.getFirstName() + " " + trainer.getLastName(), trainer.getEmail(),
                fromName, from, method, now);
        boolean cancelled = CANCEL.equals(method);

        MimeMessage message = mailSender.createMimeMessage();
        // Expéditeur : "Spoon LMS <adresse>" (au nom de l'application, pas de la personne du compte SMTP)
        message.setFrom(fromName.isEmpty() ? new InternetAddress(from) : new InternetAddress(from, fromName, "UTF-8"));
        message.setRecipient(Message.RecipientType.TO, new InternetAddress(trainer.getEmail()));
        message.setSubject((cancelled ? "Cancelled: " : "Invitation: ") + "Training – " + info.trainingTitle(), "UTF-8");

        MimeBodyPart text = new MimeBodyPart();
        text.setText(textOf(info, trainer.getFirstName(), cancelled, reason), "UTF-8");
        MimeBodyPart calendar = new MimeBodyPart();
        calendar.setDataHandler(new DataHandler(new ByteArrayDataSource(
                ics.getBytes(StandardCharsets.UTF_8), "text/calendar; charset=UTF-8; method=" + method)));
        MimeMultipart alternative = new MimeMultipart("alternative");
        alternative.addBodyPart(text);
        alternative.addBodyPart(calendar);
        MimeBodyPart body = new MimeBodyPart();
        body.setContent(alternative);

        MimeBodyPart attachment = new MimeBodyPart();
        attachment.setDataHandler(new DataHandler(new ByteArrayDataSource(
                ics.getBytes(StandardCharsets.UTF_8), "application/ics")));
        attachment.setFileName("invite.ics");

        MimeMultipart mixed = new MimeMultipart("mixed");
        mixed.addBodyPart(body);
        mixed.addBodyPart(attachment);
        message.setContent(mixed);
        return message;
    }

    // Le texte de l'email (en anglais)
    private String textOf(SessionInfo info, String firstName, boolean cancelled, String reason) {
        String dates = info.startDate().equals(info.endDate())
                ? TEXT_DATE.format(info.startDate())
                : TEXT_DATE.format(info.startDate()) + " – " + TEXT_DATE.format(info.endDate());
        StringBuilder text = new StringBuilder();
        text.append("Hello ").append(firstName).append(",\n\n");
        text.append(cancelled ? "The following training session has been cancelled:\n\n"
                : "You are invited to lead the following training session:\n\n");
        text.append("Training: ").append(info.trainingTitle()).append('\n');
        text.append("Dates: ").append(dates).append('\n');
        if (!info.location().isEmpty()) {
            text.append("Location: ").append(info.location()).append('\n');
        }
        if (cancelled && reason != null && !reason.isBlank()) {
            text.append("Reason: ").append(reason).append('\n');
        }
        text.append(cancelled ? "\nThe event has been removed from your calendar.\n"
                : "\nPlease accept or decline the invitation in your calendar.\n");
        text.append("\nSpoon Consulting – Learning team\n");
        text.append("\nThis is an automatic message from Spoon LMS. Please do not reply.\n");
        return text.toString();
    }

    // ---------- LE FICHIER .ics (RFC 5545) ----------

    // Un événement sur la journée entière ; même UID pour tous les envois d'une session ;
    // SEQUENCE = heure de l'envoi en secondes (elle augmente à chaque envoi, sans rien enregistrer)
    static String buildIcs(SessionInfo info, String attendeeName, String attendeeEmail, String organizerEmail,
                           String method, Instant now) {
        return buildIcs(info, attendeeName, attendeeEmail, "", organizerEmail, method, now);
    }

    // Avec le nom de l'organisateur : ORGANIZER;CN="Spoon LMS":mailto:… (vide = l'adresse seule)
    static String buildIcs(SessionInfo info, String attendeeName, String attendeeEmail, String organizerName,
                           String organizerEmail, String method, Instant now) {
        boolean cancelled = CANCEL.equals(method);
        List<String> lines = new ArrayList<>();
        lines.add("BEGIN:VCALENDAR");
        lines.add("PRODID:-//Spoon Consulting//Spoon LMS//EN");
        lines.add("VERSION:2.0");
        lines.add("CALSCALE:GREGORIAN");
        lines.add("METHOD:" + method);
        lines.add("BEGIN:VEVENT");
        lines.add("UID:session-" + info.sessionId() + "@spoon-lms");
        lines.add("DTSTAMP:" + ICS_STAMP.format(now.atOffset(ZoneOffset.UTC)));
        lines.add("SEQUENCE:" + now.getEpochSecond());
        lines.add("DTSTART;VALUE=DATE:" + ICS_DATE.format(info.startDate()));
        // La date de fin est EXCLUE dans ce format : fin + 1 jour
        lines.add("DTEND;VALUE=DATE:" + ICS_DATE.format(info.endDate().plusDays(1)));
        lines.add("SUMMARY:" + escape("Training – " + info.trainingTitle()));
        if (!info.location().isEmpty()) {
            lines.add("LOCATION:" + escape(info.location()));
        }
        lines.add(organizerName == null || organizerName.isEmpty()
                ? "ORGANIZER:mailto:" + organizerEmail
                : "ORGANIZER;CN=\"" + organizerName.replace("\"", "'") + "\":mailto:" + organizerEmail);
        lines.add("ATTENDEE;CN=\"" + attendeeName.replace("\"", "'") + "\";ROLE=REQ-PARTICIPANT;"
                + "PARTSTAT=NEEDS-ACTION;RSVP=TRUE:mailto:" + attendeeEmail);
        lines.add("STATUS:" + (cancelled ? "CANCELLED" : "CONFIRMED"));
        lines.add("END:VEVENT");
        lines.add("END:VCALENDAR");

        // Fins de ligne CRLF, lignes de plus de 75 octets repliées
        StringBuilder ics = new StringBuilder();
        for (String line : lines) {
            ics.append(fold(line)).append("\r\n");
        }
        return ics.toString();
    }

    // Texte : les caractères spéciaux du format sont échappés (\ ; , et retour à la ligne)
    static String escape(String value) {
        return value.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,")
                .replace("\r\n", "\\n").replace("\n", "\\n");
    }

    // Replie une ligne trop longue : 75 octets au plus, la suite commence par un espace
    private static String fold(String line) {
        StringBuilder result = new StringBuilder();
        int bytes = 0;
        for (int i = 0; i < line.length(); i++) {
            String character = String.valueOf(line.charAt(i));
            int size = character.getBytes(StandardCharsets.UTF_8).length;
            if (bytes + size > 75) {
                result.append("\r\n ");
                bytes = 1;
            }
            result.append(character);
            bytes += size;
        }
        return result.toString();
    }
}
