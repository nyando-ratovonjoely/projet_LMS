package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.company.CompanyDetailDto;
import com.spoonconsulting.lms.dto.company.CompanyListDto;
import com.spoonconsulting.lms.entity.Company;
import com.spoonconsulting.lms.entity.view.CompanyListView;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.repository.CompanyListViewRepository;
import com.spoonconsulting.lms.repository.CompanyRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyListViewRepository companyListViewRepository;
    private final CompanyRepository companyRepository;

    // Liste de toutes les entreprises (via la vue v_company_list)
    @Transactional(readOnly = true)
    public List<CompanyListDto> getAll() {
        List<CompanyListDto> result = new ArrayList<>();
        for (CompanyListView view : companyListViewRepository.findAllByOrderByNameAsc()) {
            result.add(CompanyListDto.from(view));
        }
        return result;
    }

    // Détail d'une entreprise (erreur 404 si elle n'existe pas)
    @Transactional(readOnly = true)
    public CompanyDetailDto getById(Long id) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entreprise", id));
        return CompanyDetailDto.from(company);
    }
}