package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
@ToString
public class MonthlyFeeBreakdownDto {
    //Class representing the breakdown of monthly fees for an apartment, including details about the apartment, building, and fee calculations.
    private final Long apartmentId;
    private final String apartmentNumber;
    private final String buildingAddress;
    private final LocalDate chargeMonth;
    private final BigDecimal apartmentArea;
    private final BigDecimal pricePerSquareMeter;
    private final BigDecimal areaFee;
    private final long eligibleResidentCount;
    private final BigDecimal residentFeeRate;
    private final BigDecimal residentsFee;
    private final int petCount;
    private final BigDecimal petFeeRate;
    private final BigDecimal petsFee;
    private final BigDecimal totalAmount;
}
