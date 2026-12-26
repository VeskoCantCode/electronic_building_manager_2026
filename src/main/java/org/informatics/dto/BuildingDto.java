package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@ToString
public class BuildingDto {
    private final Long id;
    private final Long companyId;
    private final String companyName;
    private final Long employeeId;
    private final String employeeFirstName;
    private final String employeeLastName;
    private final String address;
    private final Integer floors;
    private final BigDecimal commonArea;
    private final BigDecimal pricePerSquareMeter;
    private final BigDecimal residentFee;
    private final BigDecimal petFee;
    private final Boolean isActive;
    private final int apartmentCount;
    private final BigDecimal totalApartmentArea;
}
