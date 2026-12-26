package org.informatics.service;

import org.informatics.dto.ResidentDto;

import java.time.LocalDate;
import java.util.List;

public interface ResidentService {
    Long createResident(
            Long apartmentId,
            String firstName,
            String middleName,
            String lastName,
            LocalDate birthDate,
            Boolean usesElevator);

    ResidentDto getResident(Long id);

    List<ResidentDto> getAllResidents();

    void updateResident(
            Long id,
            String firstName,
            String middleName,
            String lastName,
            LocalDate birthDate,
            Boolean usesElevator);

    void deleteResident(Long id);

    void assignResidentToApartment(Long residentId, Long apartmentId);

    List<ResidentDto> getResidentsByApartment(Long apartmentId);

    List<ResidentDto> getResidentsByBuildingSortedByName(Long buildingId);

    List<ResidentDto> getResidentsByBuildingSortedByAge(Long buildingId);
}
