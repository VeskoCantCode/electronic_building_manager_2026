package org.informatics.service;

import org.informatics.data.PaymentMethod;
import org.informatics.dto.MonthlyFeeBreakdownDto;
import org.informatics.dto.MonthlyPaymentDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface MonthlyPaymentService {
    BigDecimal calculateMonthlyFee(Long apartmentId, LocalDate chargeMonth);

    MonthlyFeeBreakdownDto calculateMonthlyFeeBreakdown(Long apartmentId, LocalDate chargeMonth);

    // Creates an unpaid monthly fee by automatically calculating the amount from building rates, apartment data, and residents.
    Long createMonthlyPayment(Long apartmentId, LocalDate chargeMonth);

    List<MonthlyPaymentDto> generateMonthlyFeesForBuilding(Long buildingId, LocalDate chargeMonth);

    MonthlyPaymentDto getMonthlyPayment(Long id);

    List<MonthlyPaymentDto> getAllMonthlyPayments();

    void updateMonthlyPayment(Long id, LocalDate chargeMonth, BigDecimal totalAmount);

    void deleteMonthlyPayment(Long id);

    void registerPayment(Long monthlyPaymentId, Long employeeId, LocalDate paymentDate, PaymentMethod paymentMethod);

    List<MonthlyPaymentDto> getUnpaidMonthlyPayments();

    List<MonthlyPaymentDto> getPaidMonthlyPayments();
}
