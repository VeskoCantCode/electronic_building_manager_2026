package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.util.List;

@Getter
@AllArgsConstructor
@ToString
public class BuildingApartmentsReportDto {
    private final Long buildingId;
    private final String buildingAddress;
    private final int apartmentCount;
    private final List<ApartmentDto> apartments;
}
