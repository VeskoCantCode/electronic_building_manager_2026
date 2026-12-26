package org.informatics.service;

import org.informatics.dto.BuildingDto;

import java.math.BigDecimal;
import java.util.List;

public interface BuildingService {
    Long createBuilding(
            Long companyId,
            String address,
            Integer floors,
            BigDecimal commonArea,
            BigDecimal pricePerSquareMeter,
            BigDecimal residentFee,
            BigDecimal petFee);

    BuildingDto getBuilding(Long id);

    List<BuildingDto> getAllBuildings();

    void updateBuilding(
            Long id,
            String address,
            Integer floors,
            BigDecimal commonArea,
            BigDecimal pricePerSquareMeter,
            BigDecimal residentFee,
            BigDecimal petFee,
            Boolean isActive);

    void deleteBuilding(Long id);

    void assignBuildingToCompany(Long buildingId, Long companyId);

    void assignEmployeeToBuilding(Long buildingId, Long employeeId);

    List<BuildingDto> getBuildingsByEmployee(Long employeeId);
}
