package org.informatics.data;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.Set;

@Entity
@Table(name = "company")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@ToString
public class Company extends BaseEntity {

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY)
    @ToString.Exclude
    private Set<Employee> employees;

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY)
    @ToString.Exclude
    private Set<Building> buildings;

    @NotBlank(message = "Company name is required.")
    @Size(max = 255, message = "Company name must be at most 255 characters.")
    @Column(name = "name", nullable = false)
    private String name;

    @NotBlank(message = "Address is required.")
    @Size(max = 100, message = "Address must be at most 100 characters.")
    @Column(name = "address", nullable = false, unique = true, length = 100)
    private String address;

    @NotBlank(message = "Phone is required.")
    @Size(max = 20, message = "Phone must be at most 20 characters.")
    @Column(name = "phone", nullable = false, unique = true, length = 20)
    private String phone;

    @NotBlank(message = "Email is required.")
    @Email(message = "Email must be a valid email address.")
    @Size(max = 50, message = "Email must be at most 50 characters.")
    @Column(name = "email", nullable = false, unique = true, length = 50)
    private String email;

}