package org.informatics.data;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Set;

@Entity
@Table(name = "building")
@Getter @Setter
public class Building extends BaseEntity {

    @OneToMany(mappedBy = "building")
    private Set<Apartment> apartments;

    @NotNull(message = "Company is required.")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @NotNull(message = "Employee is required.")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @NotBlank(message = "Address is required.")
    @Size(max = 100, message = "Address must be at most 100 characters.")
    @Column(name = "address", nullable = false, length = 100)
    private String address;

    @NotNull(message = "Floors is required.")
    @Min(value = 1, message = "Floors must be at least 1.")
    @Column(name = "floors", nullable = false)
    private Integer floors;

    @NotNull(message = "Common area is required.")
    @DecimalMin(value = "0.00", message = "Common area cannot be negative.")
    @Digits(integer = 8, fraction = 2, message = "Common area must have at most 8 integer digits and 2 decimal places.")
    @Column(name = "common_area", nullable = false, precision = 10, scale = 2)
    private BigDecimal commonArea;

    @NotNull(message = "Price per square meter is required.")
    @DecimalMin(value = "0.00", message = "Price per square meter cannot be negative.")
    @Digits(integer = 8, fraction = 2, message = "Price per square meter must have at most 8 integer digits and 2 decimal places.")
    @Column(name = "price_per_square_meter", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerSquareMeter;

    @NotNull(message = "Resident fee is required.")
    @DecimalMin(value = "0.00", message = "Resident fee cannot be negative.")
    @Digits(integer = 8, fraction = 2, message = "Resident fee must have at most 8 integer digits and 2 decimal places.")
    @Column(name = "resident_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal residentFee;

    @NotNull(message = "Pet fee is required.")
    @DecimalMin(value = "0.00", message = "Pet fee cannot be negative.")
    @Digits(integer = 8, fraction = 2, message = "Pet fee must have at most 8 integer digits and 2 decimal places.")
    @Column(name = "pet_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal petFee;

    @NotNull(message = "Active status is required.")
    @Column(name = "is_active", nullable = false)
    private Boolean isActive;
}
