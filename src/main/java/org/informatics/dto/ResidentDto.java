package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDate;

@Getter
@AllArgsConstructor
@ToString
public class ResidentDto {
    private final Long id;
    private final Long apartmentId;
    private final String apartmentNumber;
    private final Long buildingId;
    private final String buildingAddress;
    private final String firstName;
    private final String middleName;
    private final String lastName;
    private final LocalDate birthDate;
    private final int age;
    private final Boolean usesElevator;
}
