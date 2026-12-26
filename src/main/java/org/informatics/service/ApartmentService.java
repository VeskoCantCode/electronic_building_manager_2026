package org.informatics.service;

import org.informatics.dto.ApartmentDto;

import java.math.BigDecimal;
import java.util.List;

public interface ApartmentService {
    Long createApartment(
            Long buildingId,
            String ownerName,
            String apartmentNumber,
            Integer floor,
            BigDecimal area,
            Integer petCount,
            Boolean isAvailable);

    ApartmentDto getApartment(Long id);

    List<ApartmentDto> getAllApartments();

    void updateApartment(
            Long id,
            String ownerName,
            String apartmentNumber,
            Integer floor,
            BigDecimal area,
            Integer petCount,
            Boolean isAvailable);

    void deleteApartment(Long id);
}
