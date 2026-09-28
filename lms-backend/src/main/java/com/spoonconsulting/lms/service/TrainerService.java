package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.trainer.TrainerListDto;
import com.spoonconsulting.lms.entity.view.TrainerListView;
import com.spoonconsulting.lms.repository.TrainerListViewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TrainerService {

    private final TrainerListViewRepository trainerListViewRepository;

    // Liste de tous les formateurs (via la vue v_trainer_list)
    @Transactional(readOnly = true)
    public List<TrainerListDto> getAll() {
        List<TrainerListDto> result = new ArrayList<>();
        for (TrainerListView view : trainerListViewRepository.findAllByOrderByLastNameAscFirstNameAsc()) {
            result.add(TrainerListDto.from(view));
        }
        return result;
    }
}