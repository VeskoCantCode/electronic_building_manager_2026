package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@ToString
public class ApartmentDto {
    private final Long id;
    private final Long buildingId;
    private final String buildingAddress;
    private final String ownerName;
    private final String apartmentNumber;
    private final Integer floor;
    private final BigDecimal area;
    private final Integer petCount;
    private final Boolean isAvailable;
    private final int residentCount;
}
