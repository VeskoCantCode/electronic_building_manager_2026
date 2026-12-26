package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.util.List;

@Getter
@AllArgsConstructor
@ToString
public class EmployeeBuildingsReportDto {
    private final Long employeeId;
    private final String employeeFirstName;
    private final String employeeLastName;
    private final Long companyId;
    private final String companyName;
    private final int buildingCount;
    private final List<BuildingDto> buildings;
}
