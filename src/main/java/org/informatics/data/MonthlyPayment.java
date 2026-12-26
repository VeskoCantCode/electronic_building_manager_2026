package org.informatics.data;


import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Getter
@Setter
@Table(name = "monthly_payment")
public class MonthlyPayment extends BaseEntity {

    //Relationships
    @NotNull(message = "Apartment is required.")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;


    //Basic attributes
    @NotNull(message = "Charge month is required.")
    @Column(name = "charge_month", nullable = false, length = 20)
    private LocalDate chargeMonth;

    @NotNull(message = "Total amount is required.")
    @DecimalMin(value = "0.00", message = "Total amount cannot be negative.")
    @Digits(integer = 8, fraction = 2, message = "Total amount must have at most 8 integer digits and 2 decimal places.")
    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @PastOrPresent(message = "Payment date cannot be in the future.")
    @Column(name = "payment_date", length = 20)
    private LocalDate paymentDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 20)
    private PaymentMethod paymentMethod;

}
