package com.spoonconsulting.lms.ai;

import com.spoonconsulting.lms.dto.quiz.QuestionData;
import com.spoonconsulting.lms.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;

// Génération des questions par l'API Gemini (Google), à partir du texte de la formation et de ses PDF.
// Utilisée quand lms.ai.provider = gemini.
@Component
@ConditionalOnProperty(name = "lms.ai.provider", havingValue = "gemini")
public class GeminiQuizAiClient implements QuizAiClient {

    // Journal du backend : les détails des erreurs de Gemini y sont écrits (jamais montrés à l'utilisateur)
    private static final Logger log = LoggerFactory.getLogger(GeminiQuizAiClient.class);

    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private final String apiKey;
    private final String model;
    // Créativité de l'IA (0 = toujours la même réponse, 1 = très varié)
    private final double temperature;
    // En cas de surcharge de Gemini (erreur 503) : nombre d'essais et attente de base entre deux essais
    private final int maxAttempts;
    private final long waitMillis;

    // Les réglages viennent de application.yaml (la clé vient de la variable d'environnement)
    public GeminiQuizAiClient(@Value("${lms.ai.gemini.url}") String url,
                              @Value("${lms.ai.gemini.api-key}") String apiKey,
                              @Value("${lms.ai.gemini.model}") String model,
                              @Value("${lms.ai.gemini.temperature}") double temperature,
                              @Value("${lms.ai.gemini.max-attempts}") int maxAttempts,
                              @Value("${lms.ai.gemini.wait-millis}") long waitMillis) {
        // Client HTTP pour appeler Gemini
        this.restClient = RestClient.builder().baseUrl(url).build();
        // Lecture/écriture du JSON ; les champs inutiles de la réponse de Gemini sont ignorés
        this.jsonMapper = JsonMapper.builder()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
        this.apiKey = apiKey;
        this.model = model;
        this.temperature = temperature;
        this.maxAttempts = maxAttempts;
        this.waitMillis = waitMillis;
    }

    @Override
    public List<QuestionData> generateQuestions(String trainingContent, List<byte[]> pdfDocuments, int numberOfQuestions) {
        // La clé doit être configurée
        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException("The AI service is not configured (missing API key)");
        }

        // 1. Le contenu envoyé : d'abord les PDF, puis la consigne
        String prompt = prompt(trainingContent, numberOfQuestions, !pdfDocuments.isEmpty());
        List<Map<String, Object>> parts = new ArrayList<>();
        for (byte[] pdf : pdfDocuments) {
            // Un PDF est envoyé encodé en texte (Base64), avec son type
            parts.add(Map.of("inline_data", Map.of(
                    "mime_type", "application/pdf",
                    "data", Base64.getEncoder().encodeToString(pdf))));
        }
        parts.add(Map.of("text", prompt));

        // La requête : le contenu + le format de réponse imposé (JSON)
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", parts)),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "responseSchema", questionSchema(),
                        "temperature", temperature));

        // Journal détaillé (niveau DEBUG) : la consigne et le nombre de PDF (pas leur contenu, trop long)
        log.debug("Gemini prompt ({} PDF document(s)): {}", pdfDocuments.size(), prompt);

        // 2. L'appel à Gemini (plusieurs essais si le modèle est surchargé : lms.ai.gemini.max-attempts)
        String rawResponse = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                rawResponse = restClient.post()
                        .uri("/{model}:generateContent", model)
                        .header("x-goog-api-key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(jsonMapper.writeValueAsString(body))
                        .retrieve()
                        .body(String.class);
                break;   // réponse reçue : on arrête d'essayer
            } catch (HttpServerErrorException.ServiceUnavailable e) {
                // Modèle surchargé (503) : on attend un peu, puis on réessaie
                log.warn("Gemini is overloaded (attempt {}/{})", attempt, maxAttempts);
                if (attempt == maxAttempts) {
                    throw new BusinessException("The AI service is busy right now. Please try again in a few minutes");
                }
                pause(waitMillis * attempt);   // attente de plus en plus longue (ex : 2 s, puis 4 s)
            } catch (HttpClientErrorException.TooManyRequests e) {
                throw new BusinessException("The AI quota has been reached. Please try again later");
            } catch (HttpStatusCodeException e) {
                // Gemini a répondu par une autre erreur : on écrit son message dans le journal
                log.error("Gemini error {} : {}", e.getStatusCode(), e.getResponseBodyAsString());
                throw new BusinessException("The AI service is unavailable. Please try again later");
            } catch (RestClientException e) {
                // Gemini n'a pas pu être joint (Internet, adresse...)
                log.error("Gemini call failed", e);
                throw new BusinessException("The AI service is unavailable. Please try again later");
            }
        }
        log.debug("Gemini response: {}", rawResponse);

        // 3. La réponse : JSON de Gemini → texte des questions → liste de QuestionData
        try {
            GeminiResponse response = jsonMapper.readValue(rawResponse, GeminiResponse.class);
            String questionsJson = extractText(response);
            return Arrays.asList(jsonMapper.readValue(questionsJson, QuestionData[].class));
        } catch (JacksonException e) {
            throw new BusinessException("The AI response is not valid. Please try again");
        }
    }

    // Attend "millis" millisecondes avant le prochain essai
    private void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("The AI request was interrupted. Please try again");
        }
    }

    // ---------- LA CONSIGNE ----------

    // Avec des PDF : les questions portent surtout sur les documents ; sinon, sur le texte de la formation
    private String prompt(String trainingContent, int numberOfQuestions, boolean hasDocuments) {
        String source = hasDocuments
                ? "- Base the questions mainly on the attached PDF documents (the course materials). "
                  + "Use the training description below only as context.\n"
                : "- Base the questions only on the training content below.\n";
        return "You are an expert trainer. Create exactly " + numberOfQuestions
                + " multiple-choice questions to assess what participants learned in the training below.\n"
                + "Rules:\n"
                + "- Each question has a clear statement and exactly 4 answers.\n"
                + "- Exactly one answer is correct; give its position in correctIndex (0 to 3).\n"
                + "- Vary the position of the correct answer.\n"
                + source
                + "- No trick questions.\n"
                + "- Write in English.\n\n"
                + "Training content:\n" + trainingContent;
    }

    // ---------- LE FORMAT DE RÉPONSE IMPOSÉ ----------

    // Une liste de questions : { statement, answers (4 textes), correctIndex }
    private Map<String, Object> questionSchema() {
        Map<String, Object> question = Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "statement", Map.of("type", "STRING"),
                        "answers", Map.of("type", "ARRAY", "items", Map.of("type", "STRING"),
                                "minItems", 4, "maxItems", 4),
                        "correctIndex", Map.of("type", "INTEGER")),
                "required", List.of("statement", "answers", "correctIndex"));
        return Map.of("type", "ARRAY", "items", question);
    }

    // ---------- LECTURE DE LA RÉPONSE ----------

    // Le texte se trouve dans : candidates[0].content.parts[0].text
    private String extractText(GeminiResponse response) {
        if (response == null || response.candidates() == null || response.candidates().isEmpty()
                || response.candidates().get(0).content() == null
                || response.candidates().get(0).content().parts() == null
                || response.candidates().get(0).content().parts().isEmpty()) {
            throw new BusinessException("The AI returned an empty response. Please try again");
        }
        return response.candidates().get(0).content().parts().get(0).text();
    }

    // La partie utile de la réponse de Gemini (le reste est ignoré)
    record GeminiResponse(List<Candidate> candidates) {
        record Candidate(Content content) {
        }

        record Content(List<Part> parts) {
        }

        record Part(String text) {
        }
    }
}