package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
@ToString
public class PaidFeeExportDto {
    private final String companyName;
    private final String employeeName;
    private final String buildingAddress;
    private final String apartmentNumber;
    private final BigDecimal amountPaid;
    private final LocalDate paymentDate;
}
