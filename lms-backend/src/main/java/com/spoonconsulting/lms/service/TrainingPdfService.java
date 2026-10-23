package com.spoonconsulting.lms.service;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import com.spoonconsulting.lms.dto.quiz.QuizDto;
import com.spoonconsulting.lms.entity.Competency;
import com.spoonconsulting.lms.entity.Lesson;
import com.spoonconsulting.lms.entity.LessonAttachment;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingCompetency;
import com.spoonconsulting.lms.entity.TrainingModule;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.repository.CompetencyRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Fiche PDF d'une formation (A4), construite avec OpenPDF.
// Tous les ids sont convertis en libellés : aucun id n'apparaît dans le PDF.
@Service
@RequiredArgsConstructor
public class TrainingPdfService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Couleur principale du projet (#16756F) et gris des bordures
    private static final Color PRIMARY = new Color(0x16, 0x75, 0x6F);
    private static final Color BORDER = new Color(0xE7, 0xEC, 0xE8);

    // Polices standard (Helvetica)
    private static final Font TITLE_FONT = new Font(Font.HELVETICA, 20, Font.BOLD, Color.BLACK);
    private static final Font SECTION_FONT = new Font(Font.HELVETICA, 13, Font.BOLD, PRIMARY);
    private static final Font BOLD_FONT = new Font(Font.HELVETICA, 10, Font.BOLD, Color.BLACK);
    private static final Font TEXT_FONT = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.BLACK);
    private static final Font SMALL_FONT = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.DARK_GRAY);

    private final TrainingRepository trainingRepository;
    private final ReferenceDataService referenceDataService;
    private final StatusHistoryService statusHistoryService;
    private final CompetencyRepository competencyRepository;
    private final TrainerRepository trainerRepository;
    private final QuizService quizService;

    // Fiche PDF de la formation (erreur 404 si elle n'existe pas)
    @Transactional(readOnly = true)
    public byte[] exportTraining(Long trainingId) {
        Training training = trainingRepository.findById(trainingId)
                .orElseThrow(() -> new ResourceNotFoundException("Training", trainingId));

        // Le flux en mémoire n'a rien à libérer ; le document, lui, est fermé par try-with-resources
        // (c'est sa fermeture qui termine l'écriture du PDF dans le flux)
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (Document document = new Document(PageSize.A4, 50, 50, 50, 60)) {
            PdfWriter writer = PdfWriter.getInstance(document, output);
            writer.setPageEvent(new Footer(LocalDate.now().format(DATE_FORMAT)));
            document.open();

            addHeader(document, training);
            addGeneralInformation(document, training);
            addTextSection(document, "Description", training.getDescription(), "No description provided.");
            addTargetPopulation(document, training);
            addTextSection(document, "Training outline", training.getOutline(), "Not provided");
            addTextSection(document, "Training outcomes", training.getOutcomes(), "Not provided");
            addCompetencies(document, training);
            addModules(document, training);
            addTrainers(document, training);
            addQuiz(document, training);
        } catch (DocumentException e) {
            throw new IllegalStateException("Impossible de générer la fiche PDF de la formation " + trainingId, e);
        }
        return output.toByteArray();
    }

    // ---------- SECTIONS ----------

    // En-tête : titre, puis statut · catégorie · durée en jours
    private void addHeader(Document document, Training training) {
        document.add(new Paragraph(training.getTitle(), TITLE_FONT));

        String status = referenceDataService.getLabel("trainingStatuses",
                statusHistoryService.getTrainingStatusId(training.getId()));
        String category = referenceDataService.getLabel("trainingCategories", training.getCategoryId());
        String days = training.getNumberOfDays().stripTrailingZeros().toPlainString() + " day(s)";

        Paragraph line = new Paragraph(status + "  ·  " + category + "  ·  " + days, SMALL_FONT);
        line.setSpacingAfter(6);
        document.add(line);
    }

    // Informations générales : tableau libellé / valeur
    private void addGeneralInformation(Document document, Training training) {
        addSectionTitle(document, "General information");
        PdfPTable table = newTable(new float[]{1, 2});
        addRow(table, "Delivery mode", referenceDataService.getLabel("deliveryModes", training.getDeliveryModeId()));
        addRow(table, "Level", referenceDataService.getLabel("trainingLevels", training.getLevelId()));
        addRow(table, "Provider", referenceDataService.getLabel("trainerTypes", training.getProviderTypeId()));
        addRow(table, "Max participants",
                training.getMaxParticipants() == null ? "—" : training.getMaxParticipants().toString());
        addRow(table, "Created on", formatDate(training.getCreatedAt()));
        addRow(table, "Last updated", formatDate(training.getUpdatedAt()));
        document.add(table);
    }

    // Section de texte libre (les retours à la ligne sont conservés par Paragraph)
    private void addTextSection(Document document, String title, String text, String emptyText) {
        addSectionTitle(document, title);
        document.add(new Paragraph(isBlank(text) ? emptyText : text.trim(), TEXT_FONT));
    }

    // Public cible : libellés des rôles, séparés par des virgules
    private void addTargetPopulation(Document document, Training training) {
        List<String> roles = new ArrayList<>();
        for (Short roleId : training.getTargetRoleIds()) {
            roles.add(referenceDataService.getLabel("targetRoles", roleId));
        }
        addSectionTitle(document, "Target population");
        document.add(new Paragraph(roles.isEmpty() ? "Not defined" : String.join(", ", roles), TEXT_FONT));
    }

    // Compétences liées : tableau Competency / Level
    private void addCompetencies(Document document, Training training) {
        addSectionTitle(document, "Linked competencies");
        if (training.getCompetencies().isEmpty()) {
            document.add(new Paragraph("No competencies linked.", TEXT_FONT));
            return;
        }
        Map<Long, String> names = competencyNames(training);
        PdfPTable table = newTable(new float[]{2, 1});
        addHeaderCell(table, "Competency");
        addHeaderCell(table, "Level");
        for (TrainingCompetency c : training.getCompetencies()) {
            addCell(table, names.getOrDefault(c.getCompetencyId(), "—"));
            addCell(table, referenceDataService.getLabel("competencyLevels", c.getCompetencyLevelId()));
        }
        document.add(table);
    }

    // Modules et leçons (1.1, 1.2…), avec les pièces jointes et le total des minutes
    private void addModules(Document document, Training training) {
        addSectionTitle(document, "Modules and lessons");
        if (training.getModules().isEmpty()) {
            document.add(new Paragraph("No module defined.", TEXT_FONT));
            return;
        }
        int totalMinutes = 0;
        int moduleNumber = 1;
        for (TrainingModule module : training.getModules()) {
            Paragraph moduleTitle = new Paragraph("Module " + moduleNumber + " – " + module.getTitle(), BOLD_FONT);
            moduleTitle.setSpacingBefore(6);
            document.add(moduleTitle);

            int lessonNumber = 1;
            for (Lesson lesson : module.getLessons()) {
                addLesson(document, lesson, moduleNumber + "." + lessonNumber);
                totalMinutes += lesson.getDurationMinutes();
                lessonNumber++;
            }
            moduleNumber++;
        }
        Paragraph total = new Paragraph("Total duration of lessons: " + totalMinutes + " min", BOLD_FONT);
        total.setSpacingBefore(6);
        document.add(total);
    }

    // Une leçon : numéro, titre, type, durée, puis ses pièces jointes
    private void addLesson(Document document, Lesson lesson, String number) {
        String type = referenceDataService.getLabel("lessonTypes", lesson.getLessonTypeId());
        Paragraph line = new Paragraph(number + "  " + lesson.getTitle()
                + "  (" + type + ", " + lesson.getDurationMinutes() + " min)", TEXT_FONT);
        line.setIndentationLeft(15);
        document.add(line);

        for (LessonAttachment attachment : lesson.getAttachments()) {
            Paragraph item = new Paragraph("• " + attachmentText(attachment), SMALL_FONT);
            item.setIndentationLeft(30);
            document.add(item);
        }
    }

    // Formateurs affectés : nom complet, type, spécialité
    private void addTrainers(Document document, Training training) {
        addSectionTitle(document, "Assigned trainers");
        List<Trainer> trainers = trainerRepository.findAllById(training.getTrainerIds());
        if (trainers.isEmpty()) {
            document.add(new Paragraph("No trainer assigned.", TEXT_FONT));
            return;
        }
        PdfPTable table = newTable(new float[]{2, 1, 2});
        addHeaderCell(table, "Name");
        addHeaderCell(table, "Type");
        addHeaderCell(table, "Specialty");
        for (Trainer trainer : trainers) {
            addCell(table, trainer.getFirstName() + " " + trainer.getLastName());
            addCell(table, referenceDataService.getLabel("trainerTypes", trainer.getTrainerTypeId()));
            addCell(table, trainer.getSpecialty());
        }
        document.add(table);
    }

    // Quiz : statut, nombre de questions et durée (prévus si pas encore généré), sans les questions
    private void addQuiz(Document document, Training training) {
        QuizDto quiz = quizService.getByTraining(training.getId());
        String status = referenceDataService.getLabel("quizStatuses",
                referenceDataService.getId("quizStatuses", quiz.statusCode()));

        addSectionTitle(document, "Quiz");
        PdfPTable table = newTable(new float[]{1, 2});
        addRow(table, "Status", status);
        addRow(table, "Number of questions", String.valueOf(quiz.numberOfQuestions()));
        addRow(table, "Duration", quiz.durationMinutes() + " min");
        document.add(table);
    }

    // ---------- PETITES AIDES DE MISE EN PAGE ----------

    // Titre de section : gras, couleur principale
    private void addSectionTitle(Document document, String title) {
        Paragraph paragraph = new Paragraph(title, SECTION_FONT);
        paragraph.setSpacingBefore(14);
        paragraph.setSpacingAfter(4);
        document.add(paragraph);
    }

    // Tableau pleine largeur, avec les largeurs relatives des colonnes
    private PdfPTable newTable(float[] widths) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        return table;
    }

    // Ligne libellé (gras) / valeur
    private void addRow(PdfPTable table, String label, String value) {
        table.addCell(cell(label, BOLD_FONT));
        table.addCell(cell(value, TEXT_FONT));
    }

    private void addHeaderCell(PdfPTable table, String text) {
        table.addCell(cell(text, BOLD_FONT));
    }

    private void addCell(PdfPTable table, String text) {
        table.addCell(cell(text, TEXT_FONT));
    }

    // Cellule avec une bordure légère
    private PdfPCell cell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "—" : text, font));
        cell.setBorderColor(BORDER);
        cell.setPadding(5);
        return cell;
    }

    // ---------- PETITES AIDES DE DONNÉES ----------

    // Noms des compétences de la formation : id → nom
    private Map<Long, String> competencyNames(Training training) {
        List<Long> ids = new ArrayList<>();
        for (TrainingCompetency c : training.getCompetencies()) {
            ids.add(c.getCompetencyId());
        }
        Map<Long, String> names = new HashMap<>();
        for (Competency competency : competencyRepository.findAllById(ids)) {
            names.put(competency.getId(), competency.getName());
        }
        return names;
    }

    // Pièce jointe : adresse du lien, ou nom du fichier
    private String attachmentText(LessonAttachment attachment) {
        if (!isBlank(attachment.getExternalLink())) {
            return attachment.getExternalLink();
        }
        return attachment.getName();
    }

    // Date au format dd/MM/yyyy (jour local du serveur), ou "—"
    private String formatDate(Instant instant) {
        return instant == null ? "—" : LocalDate.ofInstant(instant, ZoneId.systemDefault()).format(DATE_FORMAT);
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    // Pied de page de chaque page : date de génération (à gauche) et numéro de page (à droite)
    private static class Footer extends PdfPageEventHelper {

        private final String generatedOn;

        Footer(String generatedOn) {
            this.generatedOn = generatedOn;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            float y = document.bottom() - 25;
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT,
                    new Phrase(new Chunk("Generated by Spoon Consulting LMS on " + generatedOn, SMALL_FONT)),
                    document.left(), y, 0);
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                    new Phrase("Page " + writer.getPageNumber(), SMALL_FONT),
                    document.right(), y, 0);
        }
    }
}
