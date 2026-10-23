package com.spoonconsulting.lms.salesforce;

// Un employé lu dans Salesforce (objet User), avec les seules informations utiles au LMS
public record SalesforceEmployee(
        String salesforceId,      // Id du User Salesforce (18 caractères, ne change jamais)
        String employeeNumber,    // ex : EMP-1001
        String firstName,
        String lastName,
        String email,
        String phone,             // Phone, ou MobilePhone si Phone est vide
        String title,             // poste, ex : Senior Salesforce Developer
        String department,        // service, ex : Delivery
        String country            // nom du pays, ex : Madagascar
) {
}