package com.spoonconsulting.lms.service;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.spoonconsulting.lms.dto.quiz.QuizDto;
import com.spoonconsulting.lms.entity.Competency;
import com.spoonconsulting.lms.entity.Lesson;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingCompetency;
import com.spoonconsulting.lms.entity.TrainingModule;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.repository.CompetencyRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Tests de la fiche PDF d'une formation, SANS base (mocks Mockito) :
// on relit le texte du PDF produit avec OpenPDF
@ExtendWith(MockitoExtension.class)
class TrainingPdfServiceTest {

    @Mock private TrainingRepository trainingRepository;
    @Mock private ReferenceDataService referenceDataService;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private CompetencyRepository competencyRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private QuizService quizService;

    @InjectMocks private TrainingPdfService trainingPdfService;

    // Formation avec un module, une leçon, une compétence et un formateur
    private Training training() {
        Training training = new Training();
        training.setId(1L);
        training.setTitle("Salesforce Administration");
        training.setCategoryId((short) 1);
        training.setNumberOfDays(new BigDecimal("2.0"));
        training.setDeliveryModeId((short) 1);
        training.setLevelId((short) 1);
        training.setProviderTypeId((short) 1);
        training.getCompetencies().add(new TrainingCompetency(5L, (short) 1));
        training.getTrainerIds().add(3L);

        Lesson lesson = new Lesson();
        lesson.setTitle("Users and profiles");
        lesson.setLessonTypeId((short) 1);
        lesson.setDurationMinutes(45);
        TrainingModule module = new TrainingModule();
        module.setTitle("Security basics");
        module.getLessons().add(lesson);
        training.getModules().add(module);
        return training;
    }

    @Test
    void export_fullTraining_writesPdfWithTitleCategoryLessonAndTrainer() throws Exception {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(training()));
        when(statusHistoryService.getTrainingStatusId(1L)).thenReturn((short) 1);
        // Libellés : "Development" pour la catégorie, un libellé quelconque pour le reste
        when(referenceDataService.getLabel(anyString(), any())).thenAnswer(invocation ->
                "trainingCategories".equals(invocation.getArgument(0)) ? "Development" : "Some label");
        when(referenceDataService.getId("quizStatuses", "NOT_GENERATED")).thenReturn((short) 1);

        Competency competency = mock(Competency.class);
        when(competency.getId()).thenReturn(5L);
        when(competency.getName()).thenReturn("Data Security");
        when(competencyRepository.findAllById(List.of(5L))).thenReturn(List.of(competency));

        Trainer trainer = new Trainer();
        trainer.setFirstName("Aina");
        trainer.setLastName("Rakoto");
        trainer.setTrainerTypeId((short) 1);
        trainer.setSpecialty("Salesforce");
        when(trainerRepository.findAllById(any())).thenReturn(List.of(trainer));

        when(quizService.getByTraining(1L)).thenReturn(QuizDto.notGenerated(10, 15, 45));

        byte[] bytes = trainingPdfService.exportTraining(1L);

        // C'est bien un PDF
        assertTrue(new String(bytes, 0, 5, StandardCharsets.US_ASCII).startsWith("%PDF-"));

        // Le texte du PDF contient le titre, la catégorie, la leçon et le formateur
        String text = extractText(bytes);
        assertTrue(text.contains("Salesforce Administration"));
        assertTrue(text.contains("Development"));
        assertTrue(text.contains("Users and profiles"));
        assertTrue(text.contains("Aina Rakoto"));
    }

    @Test
    void export_unknownTraining_throwsNotFound() {
        when(trainingRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> trainingPdfService.exportTraining(99L));
    }

    // Texte de toutes les pages du PDF
    private String extractText(byte[] bytes) throws Exception {
        PdfReader reader = new PdfReader(bytes);
        try {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder text = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                text.append(extractor.getTextFromPage(page)).append('\n');
            }
            return text.toString();
        } finally {
            reader.close();
        }
    }
}
