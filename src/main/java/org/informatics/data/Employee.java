package org.informatics.data;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Set;

@Entity
@Getter @Setter
@Table(name = "employee")
public class Employee extends BaseEntity{
    @NotNull(message = "Company is required.")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @OneToMany(mappedBy = "employee", fetch = FetchType.LAZY)
    private Set<Building> buildings;

    @OneToMany(mappedBy = "employee", fetch = FetchType.LAZY)
    private Set<MonthlyPayment> monthly_payments;

    @NotNull(message = "Birth date is required.")
    @PastOrPresent(message = "Birth date cannot be in the future.")
    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @NotBlank(message = "First name is required.")
    @Size(max = 30, message = "First name must be at most 30 characters.")
    @Column(name = "first_name", nullable = false, length = 30)
    private String firstName;

    @NotBlank(message = "Last name is required.")
    @Size(max = 30, message = "Last name must be at most 30 characters.")
    @Column(name = "last_name", nullable = false, length = 30)
    private String lastName;

    @NotBlank(message = "Phone is required.")
    @Size(max = 20, message = "Phone must be at most 20 characters.")
    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @NotBlank(message = "Email is required.")
    @Email(message = "Email must be a valid email address.")
    @Size(max = 30, message = "Email must be at most 30 characters.")
    @Column(name = "email", nullable = false, unique = true, length = 30)
    private String email;

    @NotNull(message = "Active status is required.")
    @Column(name = "is_active", nullable = false)
    private Boolean isActive;
}
