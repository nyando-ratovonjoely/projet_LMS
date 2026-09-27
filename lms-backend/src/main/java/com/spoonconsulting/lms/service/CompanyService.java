package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.company.CompanyListDto;
import com.spoonconsulting.lms.entity.view.CompanyListView;
import com.spoonconsulting.lms.repository.CompanyListViewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyListViewRepository companyListViewRepository;

    // Liste de toutes les entreprises (via la vue v_company_list)
    @Transactional(readOnly = true)
    public List<CompanyListDto> getAll() {
        List<CompanyListDto> result = new ArrayList<>();
        for (CompanyListView view : companyListViewRepository.findAllByOrderByNameAsc()) {
            result.add(CompanyListDto.from(view));
        }
        return result;
    }
}