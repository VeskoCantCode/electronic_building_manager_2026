
package org.informatics.data;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.Set;

@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@Table(name = "apartment")
@ToString()
public class Apartment extends BaseEntity {

    // Relationships

    @OneToMany(mappedBy = "apartment", fetch = FetchType.LAZY)
    @ToString.Exclude
    private Set<Resident> residents;

    @OneToMany(mappedBy = "apartment", fetch = FetchType.LAZY)
    @ToString.Exclude
    private Set<MonthlyPayment> monthlyPayments;

    @NotNull(message = "Building is required.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "building_id", nullable = false)
    @ToString.Exclude
    private Building building;


    // Basic attributes
    @NotBlank(message = "Owner name is required.")
    @Size(max = 100, message = "Owner name must be at most 100 characters.")
    @Column(name = "owner_name", nullable = false, length = 100)
    private String ownerName;

    @NotBlank(message = "Apartment number is required.")
    @Size(max = 10, message = "Apartment number must be at most 10 characters.")
    @Column(name = "apartment_number", nullable = false, length = 10)
    private String apartmentNumber;

    @NotNull(message = "Floor is required.")
    @Min(value = 1, message = "Floor must be at least 1.")
    @Column(name = "floor", nullable = false)
    private Integer floor;

    @NotNull(message = "Area is required.")
    @DecimalMin(value = "0.01", message = "Area must be greater than 0.")
    @Digits(integer = 6, fraction = 2, message = "Area must have at most 6 integer digits and 2 decimal places.")
    @Column(name = "area", nullable = false, precision = 8, scale = 2)
    private BigDecimal area;

    @NotNull(message = "Pet count is required.")
    @Min(value = 0, message = "Pet count cannot be negative.")
    @Column(name = "pet_count", nullable = false)
    private Integer petCount;

    @NotNull(message = "Availability is required.")
    @Column(name = "is_available", nullable = false)
    private Boolean isAvailable;
}
