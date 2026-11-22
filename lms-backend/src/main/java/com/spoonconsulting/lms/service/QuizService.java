package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.ai.QuizAiClient;
import com.spoonconsulting.lms.dto.quiz.QuestionData;
import com.spoonconsulting.lms.dto.quiz.QuizDto;
import com.spoonconsulting.lms.dto.quiz.QuizUpdateRequest;
import com.spoonconsulting.lms.entity.Lesson;
import com.spoonconsulting.lms.entity.LessonAttachment;
import com.spoonconsulting.lms.entity.Quiz;
import com.spoonconsulting.lms.entity.QuizAnswer;
import com.spoonconsulting.lms.entity.QuizQuestion;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingModule;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.file.FileStorageService;
import com.spoonconsulting.lms.repository.QuizRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class QuizService {

    // Règles de calcul du quiz : lues dans application.yaml (lms.quiz.*)
    @Value("${lms.quiz.questions-per-hour}")
    private int questionsPerHour;

    @Value("${lms.quiz.min-questions}")
    private int minQuestions;

    @Value("${lms.quiz.minutes-per-question}")
    private double minutesPerQuestion;

    // Taille maximum des PDF envoyés à l'IA pour une génération (en Mo, au total)
    @Value("${lms.quiz.max-pdf-size-mb}")
    private int maxPdfSizeMb;

    private final QuizRepository quizRepository;
    private final TrainingRepository trainingRepository;
    private final ReferenceDataService referenceDataService;
    private final StatusHistoryService statusHistoryService;
    private final AuditService auditService;
    private final QuizAiClient quizAiClient;
    private final FileStorageService fileStorageService;

    // ---------- LECTURE ----------

    // Le quiz d'une formation ; sans quiz : NOT_GENERATED avec le nombre de questions et la durée prévus
    @Transactional(readOnly = true)
    public QuizDto getByTraining(Long trainingId) {
        Training training = findTraining(trainingId);
        int totalMinutes = totalLessonMinutes(training);

        Optional<Quiz> quiz = quizRepository.findByTrainingId(trainingId);
        if (quiz.isEmpty()) {
            int count = numberOfQuestions(totalMinutes);
            return QuizDto.notGenerated(count, durationMinutes(count), totalMinutes);
        }
        return QuizDto.from(quiz.get(), statusHistoryService.getQuizStatusCode(quiz.get().getId()), totalMinutes);
    }

    // ---------- GÉNÉRATION (une seule fois) ----------

    @Transactional
    public void generate(Long trainingId) {
        Training training = findTraining(trainingId);

        // Règle 1 : un seul quiz par formation, généré une seule fois
        if (quizRepository.existsByTrainingId(trainingId)) {
            throw new BusinessException("A quiz has already been generated for this training");
        }

        // Règle 2 : la formation ne doit pas être archivée
        if (statusHistoryService.getTrainingStatusCode(trainingId).equals("ARCHIVED")) {
            throw new BusinessException("Cannot generate a quiz for an archived training");
        }

        // Règle 3 : au moins une leçon
        int totalMinutes = totalLessonMinutes(training);
        if (totalMinutes == 0) {
            throw new BusinessException("The training must have at least one lesson to generate a quiz");
        }

        // Règle 4 : calcul du nombre de questions, puis appel à l'IA (texte de la formation + ses PDF)
        int count = numberOfQuestions(totalMinutes);
        List<QuestionData> questions = quizAiClient.generateQuestions(
                trainingContent(training), collectPdfs(training), count);

        // Règle 5 : la réponse de l'IA doit être complète et correcte (sinon rien n'est enregistré)
        checkQuestions(questions, count, "The AI response is not valid: ");

        // Enregistrement : quiz + questions + réponses (cascade)
        Quiz quiz = new Quiz();
        quiz.setTrainingId(trainingId);
        quiz.setNumberOfQuestions(count);
        quiz.setDurationMinutes(durationMinutes(count));
        quiz.setGeneratedAt(Instant.now());
        addQuestions(quiz, questions);
        Quiz saved = quizRepository.save(quiz);

        // Statut GENERATED + historique du contenu (ce que l'IA a proposé)
        statusHistoryService.changeQuizStatus(saved.getId(), "GENERATED");
        auditService.logCreate(AuditedEntity.QUIZ, saved.getId(), snapshot(saved));
    }

    // ---------- CORRECTIONS DE L'ADMIN ----------

    @Transactional
    public void update(Long trainingId, QuizUpdateRequest request) {
        Quiz quiz = findQuiz(trainingId);

        // Règle 6 : seul un quiz non validé peut être corrigé
        if (!statusHistoryService.getQuizStatusCode(quiz.getId()).equals("GENERATED")) {
            throw new BusinessException("A validated quiz cannot be modified");
        }

        // Règle 6 : même nombre de questions, toutes complètes
        checkQuestions(request.questions(), quiz.getNumberOfQuestions(), "");

        // Photo avant → questions remplacées → photo après + historique (ce que l'admin a corrigé)
        Map<String, String> before = snapshot(quiz);
        quiz.getQuestions().clear();
        quizRepository.flush();
        addQuestions(quiz, request.questions());
        quizRepository.save(quiz);
        auditService.logUpdate(AuditedEntity.QUIZ, quiz.getId(), before, snapshot(quiz));
    }

    // ---------- VALIDATION ----------

    @Transactional
    public void validate(Long trainingId) {
        Quiz quiz = findQuiz(trainingId);

        // Règle 7 : un quiz ne se valide qu'une fois (il devient définitif)
        if (!statusHistoryService.getQuizStatusCode(quiz.getId()).equals("GENERATED")) {
            throw new BusinessException("This quiz is already validated");
        }

        statusHistoryService.changeQuizStatus(quiz.getId(), "VALIDATED");
    }

    // ---------- CALCULS ----------

    // Durée réelle de la formation : somme des durées de ses leçons (en minutes)
    private int totalLessonMinutes(Training training) {
        int total = 0;
        for (TrainingModule module : training.getModules()) {
            for (Lesson lesson : module.getLessons()) {
                total += lesson.getDurationMinutes();
            }
        }
        return total;
    }

    // N questions par heure de leçons, avec un minimum (valeurs de la configuration)
    private int numberOfQuestions(int totalMinutes) {
        int count = (int) Math.round(totalMinutes / 60.0 * questionsPerHour);
        return Math.max(minQuestions, count);
    }

    // N minutes par question, arrondies au-dessus
    private int durationMinutes(int numberOfQuestions) {
        return (int) Math.ceil(numberOfQuestions * minutesPerQuestion);
    }

    // ---------- RÈGLES ----------

    // Le bon nombre de questions, chacune avec 4 réponses non vides et une bonne réponse entre 0 et 3
    private void checkQuestions(List<QuestionData> questions, int expectedCount, String prefix) {
        if (questions == null || questions.size() != expectedCount) {
            throw new BusinessException(prefix + "the quiz must contain exactly " + expectedCount + " questions");
        }
        for (QuestionData q : questions) {
            if (q.statement() == null || q.statement().isBlank()) {
                throw new BusinessException(prefix + "every question must have a statement");
            }
            if (q.answers() == null || q.answers().size() != 4) {
                throw new BusinessException(prefix + "every question must have exactly 4 answers");
            }
            for (String answer : q.answers()) {
                if (answer == null || answer.isBlank()) {
                    throw new BusinessException(prefix + "every answer must have a text");
                }
            }
            if (q.correctIndex() == null || q.correctIndex() < 0 || q.correctIndex() > 3) {
                throw new BusinessException(prefix + "every question must have one correct answer");
            }
        }
    }

    // ---------- REMPLISSAGE ----------

    // Questions dans l'ordre, et 4 réponses par question (une seule correcte)
    private void addQuestions(Quiz quiz, List<QuestionData> questions) {
        int questionPosition = 1;
        for (QuestionData data : questions) {
            QuizQuestion question = new QuizQuestion();
            question.setQuiz(quiz);
            question.setStatement(data.statement().trim());
            question.setPosition(questionPosition++);

            for (int i = 0; i < data.answers().size(); i++) {
                QuizAnswer answer = new QuizAnswer();
                answer.setQuestion(question);
                answer.setText(data.answers().get(i).trim());
                answer.setCorrect(i == data.correctIndex());
                answer.setPosition(i + 1);
                question.getAnswers().add(answer);
            }
            quiz.getQuestions().add(question);
        }
    }

    // ---------- CONTENU ENVOYÉ À L'IA ----------

    // PDF importés de la formation, dans l'ordre des leçons, dans la limite de 10 Mo au total
    private List<byte[]> collectPdfs(Training training) {
        List<byte[]> pdfs = new ArrayList<>();
        long totalSize = 0;
        for (TrainingModule module : training.getModules()) {
            for (Lesson lesson : module.getLessons()) {
                for (LessonAttachment attachment : lesson.getAttachments()) {
                    // Seuls les PDF importés ont un contenu (pas les liens, ni les anciens fichiers)
                    if (attachment.getFileUrl() == null) {
                        continue;
                    }
                    byte[] content;
                    try {
                        content = fileStorageService.readPdf(attachment.getFileUrl());
                    } catch (ResourceNotFoundException e) {
                        continue;   // fichier absent du disque : on l'ignore
                    }
                    // Limite de taille atteinte : on garde les PDF déjà pris
                    if (totalSize + content.length > maxPdfSizeMb * 1024L * 1024L) {
                        return pdfs;
                    }
                    pdfs.add(content);
                    totalSize += content.length;
                }
            }
        }
        return pdfs;
    }

    // Contenu de la formation envoyé à l'IA (texte simple), avec le nom des PDF de chaque leçon
    private String trainingContent(Training training) {
        StringBuilder text = new StringBuilder();
        text.append("Title: ").append(training.getTitle()).append("\n");
        if (training.getDescription() != null) {
            text.append("Description: ").append(training.getDescription()).append("\n");
        }
        if (training.getOutline() != null) {
            text.append("Outline: ").append(training.getOutline()).append("\n");
        }
        if (training.getOutcomes() != null) {
            text.append("Outcomes: ").append(training.getOutcomes()).append("\n");
        }
        text.append("Modules:\n");
        for (TrainingModule module : training.getModules()) {
            text.append("- ").append(module.getTitle()).append("\n");
            for (Lesson lesson : module.getLessons()) {
                text.append("  - Lesson: ").append(lesson.getTitle())
                        .append(" (").append(referenceDataService.getCode("lessonTypes", lesson.getLessonTypeId()))
                        .append(", ").append(lesson.getDurationMinutes()).append(" min)\n");
                // Les PDF de la leçon (leur contenu est joint à la requête)
                for (LessonAttachment attachment : lesson.getAttachments()) {
                    if (attachment.getFileUrl() != null) {
                        text.append("    - PDF document: ").append(attachment.getName()).append("\n");
                    }
                }
            }
        }
        return text.toString();
    }

    // ---------- HISTORIQUE ----------

    // "Photo" du quiz : réglages + questions en texte (la bonne réponse est marquée d'une *)
    private Map<String, String> snapshot(Quiz quiz) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("numberOfQuestions", AuditService.str(quiz.getNumberOfQuestions()));
        values.put("durationMinutes", AuditService.str(quiz.getDurationMinutes()));

        List<String> questions = new ArrayList<>();
        for (QuizQuestion q : quiz.getQuestions()) {
            List<String> answers = new ArrayList<>();
            for (QuizAnswer a : q.getAnswers()) {
                answers.add(a.getCorrect() ? a.getText() + "*" : a.getText());
            }
            questions.add(q.getPosition() + ". " + q.getStatement() + " [" + String.join(" | ", answers) + "]");
        }
        values.put("questions", String.join("\n", questions));
        return values;
    }

    // ---------- UTILITAIRES ----------

    private Training findTraining(Long trainingId) {
        return trainingRepository.findById(trainingId)
                .orElseThrow(() -> new ResourceNotFoundException("Training", trainingId));
    }

    private Quiz findQuiz(Long trainingId) {
        return quizRepository.findByTrainingId(trainingId)
                .orElseThrow(() -> new BusinessException("No quiz has been generated for this training yet"));
    }
}