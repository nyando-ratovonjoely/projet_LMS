package com.spoonconsulting.lms.salesforce;

import java.util.List;

// Accès aux employés de l'entreprise dans Salesforce.
// Le reste du LMS ne connaît que cette interface (même principe que QuizAiClient).
public interface SalesforceClient {

    // Les employés actifs (avec un numéro d'employé), triés par nom
    List<SalesforceEmployee> findActiveEmployees();

    // Un employé actif à partir de son Id Salesforce (erreur s'il n'existe pas ou n'est plus actif)
    SalesforceEmployee findActiveEmployee(String salesforceId);
}