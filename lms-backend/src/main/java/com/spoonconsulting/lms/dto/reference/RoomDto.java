package com.spoonconsulting.lms.dto.reference;

import com.spoonconsulting.lms.entity.Room;

public record RoomDto(Long id, Long countryId, String name, Integer capacity) {

    public static RoomDto from(Room room) {
        return new RoomDto(room.getId(), room.getCountryId(), room.getName(), room.getCapacity());
    }
}