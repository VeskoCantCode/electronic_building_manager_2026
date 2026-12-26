package org.informatics.data;


import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@Table(name = "resident")
public class Resident extends BaseEntity {

    @NotNull(message = "Apartment is required.")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @NotBlank(message = "First name is required.")
    @Size(max = 30, message = "First name must be at most 30 characters.")
    @Column(name = "first_name", nullable = false, length = 30)
    private String firstName;

    @NotBlank(message = "Middle name is required.")
    @Size(max = 30, message = "Middle name must be at most 30 characters.")
    @Column(name = "middle_name", nullable = false, length = 30)
    private String middleName;

    @NotBlank(message = "Last name is required.")
    @Size(max = 30, message = "Last name must be at most 30 characters.")
    @Column(name = "last_name", nullable = false, length = 30)
    private String lastName;

    @NotNull(message = "Birth date is required.")
    @PastOrPresent(message = "Birth date cannot be in the future.")
    @Column(name = "birth_date", nullable = false, length = 20)
    private LocalDate birthDate;

    @NotNull(message = "Elevator usage flag is required.")
    @Column(name = "uses_elevator", nullable = false)
    private Boolean usesElevator;
}
