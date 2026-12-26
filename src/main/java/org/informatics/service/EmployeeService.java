package org.informatics.service;

import org.informatics.dto.EmployeeDto;

import java.time.LocalDate;
import java.util.List;

public interface EmployeeService {
    Long createEmployee(Long companyId, String firstName, String lastName, LocalDate birthDate, String phone, String email);

    EmployeeDto getEmployee(Long id);

    List<EmployeeDto> getAllEmployees();

    void updateEmployee(Long id, String firstName, String lastName, LocalDate birthDate, String phone, String email, Boolean isActive);

    void deleteEmployee(Long id);

    List<EmployeeDto> getEmployeesByCompanySortedByName(Long companyId);

    List<EmployeeDto> getEmployeesByCompanySortedByBuildingCount(Long companyId);
}
