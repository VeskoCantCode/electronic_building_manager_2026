package org.informatics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;
import org.informatics.data.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
@ToString
public class MonthlyPaymentDto {
    private final Long id;
    private final Long apartmentId;
    private final String apartmentNumber;
    private final Long buildingId;
    private final String buildingAddress;
    private final Long companyId;
    private final String companyName;
    private final Long employeeId;
    private final String employeeFirstName;
    private final String employeeLastName;
    private final LocalDate chargeMonth;
    private final BigDecimal totalAmount;
    private final LocalDate paymentDate;
    private final PaymentMethod paymentMethod;
    private final boolean paid;
}
