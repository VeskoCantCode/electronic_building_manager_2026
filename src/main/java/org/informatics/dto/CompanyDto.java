package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@ToString
public class CompanyDto {
    private final Long id;
    private final String name;
    private final String address;
    private final String phone;
    private final String email;
    private final int employeeCount;
    private final int buildingCount;
    private final BigDecimal collectedRevenue;
}
