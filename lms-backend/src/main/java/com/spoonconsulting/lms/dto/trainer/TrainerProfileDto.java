package com.spoonconsulting.lms.dto.trainer;

import com.spoonconsulting.lms.dto.session.SessionListDto;
import com.spoonconsulting.lms.dto.training.TrainingListDto;

import java.util.List;

// Fiche détaillée d'un formateur : ses informations, ses formations et ses sessions.
// On réutilise les DTO des listes (mêmes vues SQL) : pas de nouveau format de ligne.
public record TrainerProfileDto(
        TrainerListDto trainer,          // informations + statut + type + pays + entreprise (v_trainer_list)
        List<TrainingListDto> trainings, // ses formations (v_training_list), triées par titre
        List<SessionListDto> sessions    // ses sessions (v_session_list), les plus récentes en premier
) {
}
