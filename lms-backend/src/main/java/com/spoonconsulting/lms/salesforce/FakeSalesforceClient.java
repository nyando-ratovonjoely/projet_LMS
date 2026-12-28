package com.spoonconsulting.lms.salesforce;

import com.spoonconsulting.lms.exception.BusinessException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

// Faux Salesforce : 10 employés fictifs, sans appel externe (même principe que FakeQuizAiClient).
// Utilisé seulement dans le profil "offline" (démonstration sans Internet).
@Component
@Profile("offline")
public class FakeSalesforceClient implements SalesforceClient {

    // Triés par nom, comme la vraie requête (ORDER BY LastName, FirstName)
    private static final List<SalesforceEmployee> EMPLOYEES = List.of(
            new SalesforceEmployee("005DEMO00000000001", "EMP-1001", "Anjara", "Andriamihaja",
                    "anjara.andriamihaja@spoonconsulting.com", "+261 34 12 345 01",
                    "Salesforce Technical Architect", "Delivery", "Madagascar"),
            new SalesforceEmployee("005DEMO00000000002", "EMP-1002", "Tahina", "Andrianarisoa",
                    "tahina.andrianarisoa@spoonconsulting.com", "+261 34 12 345 02",
                    "Senior Salesforce Developer", "Delivery", "Madagascar"),
            new SalesforceEmployee("005DEMO00000000003", "EMP-1003", "Rohan", "Beeharry",
                    "rohan.beeharry@spoonconsulting.com", "+230 5 712 3403",
                    "Sales Cloud Consultant", "Consulting", "Mauritius"),
            new SalesforceEmployee("005DEMO00000000004", "EMP-1004", "Anisha", "Dookhun",
                    "anisha.dookhun@spoonconsulting.com", "+230 5 712 3404",
                    "Service Cloud Consultant", "Consulting", "Mauritius"),
            new SalesforceEmployee("005DEMO00000000005", "EMP-1005", "Nirina", "Rajaonarison",
                    "nirina.rajaonarison@spoonconsulting.com", "+261 34 12 345 05",
                    "Salesforce Administrator", "Delivery", "Madagascar"),
            new SalesforceEmployee("005DEMO00000000006", "EMP-1006", "Fitia", "Rakotoarisoa",
                    "fitia.rakotoarisoa@spoonconsulting.com", "+261 34 12 345 06",
                    "Business Analyst", "Consulting", "Madagascar"),
            new SalesforceEmployee("005DEMO00000000007", "EMP-1007", "Kavish", "Ramdin",
                    "kavish.ramdin@spoonconsulting.com", "+230 5 712 3407",
                    "Experience Cloud Developer", "Delivery", "Mauritius"),
            new SalesforceEmployee("005DEMO00000000008", "EMP-1008", "Sitraka", "Randrianasolo",
                    "sitraka.randrianasolo@spoonconsulting.com", "+261 34 12 345 08",
                    "Marketing Cloud Consultant", "Consulting", "Madagascar"),
            new SalesforceEmployee("005DEMO00000000009", "EMP-1009", "Mihaja", "Razanakoto",
                    "mihaja.razanakoto@spoonconsulting.com", "+261 34 12 345 09",
                    "Data Migration Specialist", "Delivery", "Madagascar"),
            new SalesforceEmployee("005DEMO00000000010", "EMP-1010", "Yovan", "Soobrayen",
                    "yovan.soobrayen@spoonconsulting.com", "+230 5 712 3410",
                    "Salesforce Project Manager", "Project Management", "Mauritius")
    );

    @Override
    public List<SalesforceEmployee> findActiveEmployees() {
        return EMPLOYEES;
    }

    // Même message d'erreur que le vrai client si l'employé n'existe pas
    @Override
    public SalesforceEmployee findActiveEmployee(String salesforceId) {
        for (SalesforceEmployee employee : EMPLOYEES) {
            if (employee.salesforceId().equals(salesforceId)) {
                return employee;
            }
        }
        throw new BusinessException("This employee was not found in Salesforce or is no longer active");
    }
}
