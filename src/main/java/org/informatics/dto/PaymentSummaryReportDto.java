package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

@Getter
@AllArgsConstructor
@ToString
public class PaymentSummaryReportDto {
    private final Long entityId;
    private final String entityName;
    private final int paymentCount;
    private final BigDecimal totalAmount;
    private final List<MonthlyPaymentDto> payments;
}
