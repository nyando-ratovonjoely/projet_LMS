package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {

    // Toutes les salles, triées par nom
    List<Room> findAllByOrderByNameAsc();
}