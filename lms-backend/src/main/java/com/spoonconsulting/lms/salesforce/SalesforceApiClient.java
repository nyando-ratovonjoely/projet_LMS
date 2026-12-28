package com.spoonconsulting.lms.salesforce;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.spoonconsulting.lms.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

// Lecture des employés dans Salesforce, avec l'API REST :
// 1. un jeton d'accès (OAuth 2.0, flux Client Credentials)
// 2. une requête SOQL sur l'objet User
// Pas utilisé dans le profil "offline" (remplacé par FakeSalesforceClient)
@Component
@Profile("!offline")
public class SalesforceApiClient implements SalesforceClient {

    private static final Logger log = LoggerFactory.getLogger(SalesforceApiClient.class);

    // Les employés = les Users actifs qui ont un numéro d'employé
    private static final String EMPLOYEE_QUERY =
            "SELECT Id, EmployeeNumber, FirstName, LastName, Email, Phone, MobilePhone, Title, Department, Country "
            + "FROM User WHERE IsActive = true AND EmployeeNumber != null";

    // Format d'un Id Salesforce : 15 ou 18 lettres et chiffres
    private static final String SALESFORCE_ID_PATTERN = "[a-zA-Z0-9]{15,18}";

    private final RestClient restClient = RestClient.create();
    private final JsonMapper jsonMapper = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)   // champs inutiles ignorés
            .build();

    private final String domain;
    private final String clientId;
    private final String clientSecret;
    private final String apiVersion;

    // Les réglages viennent de application.yaml ; les secrets, de config/secrets.yaml
    public SalesforceApiClient(@Value("${lms.salesforce.domain}") String domain,
                               @Value("${lms.salesforce.client-id}") String clientId,
                               @Value("${lms.salesforce.client-secret}") String clientSecret,
                               @Value("${lms.salesforce.api-version}") String apiVersion) {
        this.domain = domain;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.apiVersion = apiVersion;
    }

    // ---------- CE QUE LE LMS DEMANDE ----------

    @Override
    public List<SalesforceEmployee> findActiveEmployees() {
        return query(EMPLOYEE_QUERY + " ORDER BY LastName, FirstName");
    }

    @Override
    public SalesforceEmployee findActiveEmployee(String salesforceId) {
        // Sécurité : l'Id est inséré dans la requête SOQL, il doit avoir le format d'un Id Salesforce
        if (salesforceId == null || !salesforceId.matches(SALESFORCE_ID_PATTERN)) {
            throw new BusinessException("Invalid Salesforce employee id");
        }
        List<SalesforceEmployee> found = query(EMPLOYEE_QUERY + " AND Id = '" + salesforceId + "'");
        if (found.isEmpty()) {
            throw new BusinessException("This employee was not found in Salesforce or is no longer active");
        }
        return found.get(0);
    }

    // ---------- 1. LE JETON D'ACCÈS (OAuth 2.0, Client Credentials) ----------

    private TokenResponse getToken() {
        if (domain.isBlank() || clientId.isBlank() || clientSecret.isBlank()) {
            throw new BusinessException("Salesforce is not configured");
        }

        // Le LMS s'identifie avec son identifiant et son secret (comme dans PowerShell)
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        try {
            String raw = restClient.post()
                    .uri(domain + "/services/oauth2/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(String.class);
            return jsonMapper.readValue(raw, TokenResponse.class);
        } catch (HttpStatusCodeException e) {
            // Salesforce refuse (identifiant, secret, Run As...) : détail dans le journal
            log.error("Salesforce token error {} : {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new BusinessException("Unable to connect to Salesforce. Please check the configuration");
        } catch (RestClientException | JacksonException e) {
            log.error("Salesforce token call failed", e);
            throw new BusinessException("Salesforce is unavailable. Please try again later");
        }
    }

    // ---------- 2. LA REQUÊTE SOQL ----------

    private List<SalesforceEmployee> query(String soql) {
        TokenResponse token = getToken();
        try {
            // {q} : la requête est encodée automatiquement dans l'adresse
            String raw = restClient.get()
                    .uri(token.instanceUrl() + "/services/data/{version}/query?q={q}", apiVersion, soql)
                    .header("Authorization", "Bearer " + token.accessToken())
                    .retrieve()
                    .body(String.class);
            QueryResponse response = jsonMapper.readValue(raw, QueryResponse.class);

            List<SalesforceEmployee> employees = new ArrayList<>();
            for (UserRecord user : response.records()) {
                employees.add(toEmployee(user));
            }
            return employees;
        } catch (HttpStatusCodeException e) {
            log.error("Salesforce query error {} : {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new BusinessException("Unable to read the employees from Salesforce");
        } catch (RestClientException | JacksonException e) {
            log.error("Salesforce query failed", e);
            throw new BusinessException("Salesforce is unavailable. Please try again later");
        }
    }

    // User Salesforce → employé du LMS (Phone, ou MobilePhone si Phone est vide)
    private SalesforceEmployee toEmployee(UserRecord user) {
        String phone = (user.phone() != null && !user.phone().isBlank()) ? user.phone() : user.mobilePhone();
        return new SalesforceEmployee(user.id(), user.employeeNumber(), user.firstName(), user.lastName(),
                user.email(), phone, user.title(), user.department(), user.country());
    }

    // ---------- LES RÉPONSES DE SALESFORCE (seulement les champs utiles) ----------

    // Réponse de /services/oauth2/token
    record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("instance_url") String instanceUrl) {
    }

    // Réponse de /query : la liste des enregistrements
    record QueryResponse(List<UserRecord> records) {
    }

    // Un User, avec les noms de champs de Salesforce
    record UserRecord(
            @JsonProperty("Id") String id,
            @JsonProperty("EmployeeNumber") String employeeNumber,
            @JsonProperty("FirstName") String firstName,
            @JsonProperty("LastName") String lastName,
            @JsonProperty("Email") String email,
            @JsonProperty("Phone") String phone,
            @JsonProperty("MobilePhone") String mobilePhone,
            @JsonProperty("Title") String title,
            @JsonProperty("Department") String department,
            @JsonProperty("Country") String country) {
    }
}