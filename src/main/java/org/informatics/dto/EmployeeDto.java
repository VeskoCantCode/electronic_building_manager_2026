package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDate;

@Getter
@AllArgsConstructor
@ToString
public class EmployeeDto {
    private final Long id;
    private final Long companyId;
    private final String companyName;
    private final String firstName;
    private final String lastName;
    private final LocalDate birthDate;
    private final String phone;
    private final String email;
    private final Boolean isActive;
    private final int buildingCount;
}
