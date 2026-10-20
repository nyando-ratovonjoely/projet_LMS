package com.spoonconsulting.lms.salesforce;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Les employés de l'entreprise, lus dans Salesforce
@RestController
@RequestMapping("/api/salesforce")
@RequiredArgsConstructor
public class SalesforceController {

    private final SalesforceClient salesforceClient;

    // GET /api/salesforce/employees → les employés actifs
    @GetMapping("/employees")
    public List<SalesforceEmployee> getEmployees() {
        return salesforceClient.findActiveEmployees();
    }
}