package org.informatics.service.impl;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.informatics.dao.CompanyDao;
import org.informatics.dao.EmployeeDao;
import org.informatics.data.Building;
import org.informatics.data.Company;
import org.informatics.data.Employee;
import org.informatics.dto.EmployeeDto;
import org.informatics.service.EmployeeService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class EmployeeServiceImpl implements EmployeeService {
    private static final Comparator<EmployeeDto> BY_NAME = Comparator
            .comparing(EmployeeDto::getLastName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(EmployeeDto::getFirstName, String.CASE_INSENSITIVE_ORDER);

    private static final Comparator<EmployeeDto> BY_BUILDING_COUNT = Comparator
            .comparingInt(EmployeeDto::getBuildingCount)
            .reversed()
            .thenComparing(BY_NAME);

    private final EmployeeDao employeeDao;
    private final CompanyDao companyDao;
    private final SessionFactory sessionFactory;

    public EmployeeServiceImpl(EmployeeDao employeeDao, CompanyDao companyDao, SessionFactory sessionFactory) {
        this.employeeDao = employeeDao;
        this.companyDao = companyDao;
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Long createEmployee(
            Long companyId,
            String firstName,
            String lastName,
            LocalDate birthDate,
            String phone,
            String email) {
        requireId(companyId, "Company id");
        validateEmployeeDetails(firstName, lastName, birthDate, phone, email);

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Company company = companyDao.readById(session, companyId);
                if (company == null) {
                    throw new IllegalArgumentException("Company not found.");
                }

                Employee employee = new Employee();
                employee.setCompany(company);
                employee.setFirstName(firstName.trim());
                employee.setLastName(lastName.trim());
                employee.setBirthDate(birthDate);
                employee.setPhone(phone.trim());
                employee.setEmail(email.trim());
                employee.setIsActive(true);

                employeeDao.create(session, employee);
                transaction.commit();
                return employee.getId();
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    @Override
    public EmployeeDto getEmployee(Long id) {
        requireId(id, "Employee id");
        try (Session session = sessionFactory.openSession()) {
            Employee employee = employeeDao.readById(session, id);
            if (employee == null) {
                throw new IllegalArgumentException("Employee not found.");
            }
            return toDto(employee);
        }
    }

    @Override
    public List<EmployeeDto> getAllEmployees() {
        try (Session session = sessionFactory.openSession()) {
            return employeeDao.readAll(session).stream()
                    .map(this::toDto)
                    .toList();
        }
    }

    @Override
    public void updateEmployee(
            Long id,
            String firstName,
            String lastName,
            LocalDate birthDate,
            String phone,
            String email,
            Boolean isActive) {
        requireId(id, "Employee id");
        validateEmployeeDetails(firstName, lastName, birthDate, phone, email);
        if (isActive == null) {
            throw new IllegalArgumentException("Active status is required.");
        }

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Employee employee = employeeDao.readById(session, id);
                if (employee == null) {
                    throw new IllegalArgumentException("Employee not found.");
                }

                if (!isActive) {
                    reassignBuildings(employee);
                }

                Employee updatedEmployee = new Employee();
                updatedEmployee.setFirstName(firstName.trim());
                updatedEmployee.setLastName(lastName.trim());
                updatedEmployee.setBirthDate(birthDate);
                updatedEmployee.setPhone(phone.trim());
                updatedEmployee.setEmail(email.trim());
                updatedEmployee.setIsActive(isActive);
                employeeDao.update(session, id, updatedEmployee);

                transaction.commit();
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    @Override
    public void deleteEmployee(Long id) {
        requireId(id, "Employee id");
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Employee employee = employeeDao.readById(session, id);
                if (employee == null) {
                    throw new IllegalArgumentException("Employee not found.");
                }
                if (employee.getMonthly_payments() != null && !employee.getMonthly_payments().isEmpty()) {
                    throw new IllegalStateException(
                            "Employee cannot be deleted because recorded payments reference this employee.");
                }

                reassignBuildings(employee);
                session.flush();
                employeeDao.delete(session, id);
                transaction.commit();
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    @Override
    public List<EmployeeDto> getEmployeesByCompanySortedByName(Long companyId) {
        List<EmployeeDto> employees = new ArrayList<>(loadEmployeesByCompany(companyId));
        employees.sort(BY_NAME);
        return employees;
    }

    @Override
    public List<EmployeeDto> getEmployeesByCompanySortedByBuildingCount(Long companyId) {
        List<EmployeeDto> employees = new ArrayList<>(loadEmployeesByCompany(companyId));
        employees.sort(BY_BUILDING_COUNT);
        return employees;
    }

    private List<EmployeeDto> loadEmployeesByCompany(Long companyId) {
        requireId(companyId, "Company id");
        try (Session session = sessionFactory.openSession()) {
            Company company = companyDao.readById(session, companyId);
            if (company == null) {
                throw new IllegalArgumentException("Company not found.");
            }
            Set<Employee> employees = company.getEmployees();
            if (employees == null || employees.isEmpty()) {
                return List.of();
            }
            return employees.stream()
                    .map(this::toDto)
                    .toList();
        }
    }

    private void reassignBuildings(Employee employee) {
        Set<Building> buildings = employee.getBuildings();
        if (buildings == null || buildings.isEmpty()) {
            return;
        }

        Map<Long, Integer> extraAssignments = new HashMap<>();
        for (Building building : new ArrayList<>(buildings)) {
            Employee nextEmployee = findEmployeeWithFewestBuildings(
                    building.getCompany(), employee.getId(), extraAssignments);
            building.setEmployee(nextEmployee);
            extraAssignments.merge(nextEmployee.getId(), 1, Integer::sum);
        }
        buildings.clear();
    }

    private Employee findEmployeeWithFewestBuildings(
            Company company,
            Long excludedEmployeeId,
            Map<Long, Integer> extraAssignments) {
        Set<Employee> employees = company.getEmployees();
        Employee selected = null;
        int selectedCount = Integer.MAX_VALUE;

        if (employees != null) {
            for (Employee candidate : employees) {
                if (candidate.getId().equals(excludedEmployeeId) || !Boolean.TRUE.equals(candidate.getIsActive())) {
                    continue;
                }
                int assignedBuildings = candidate.getBuildings() == null ? 0 : candidate.getBuildings().size();
                assignedBuildings += extraAssignments.getOrDefault(candidate.getId(), 0);
                boolean fewerBuildings = assignedBuildings < selectedCount;
                boolean sameCountAndLowerId = assignedBuildings == selectedCount
                        && (selected == null || candidate.getId() < selected.getId());
                if (selected == null || fewerBuildings || sameCountAndLowerId) {
                    selected = candidate;
                    selectedCount = assignedBuildings;
                }
            }
        }

        if (selected == null) {
            throw new IllegalStateException(
                    "Employee has assigned buildings, but the company has no other active employee to receive them.");
        }
        return selected;
    }

    private EmployeeDto toDto(Employee employee) {
        Company company = employee.getCompany();
        int buildingCount = employee.getBuildings() == null ? 0 : employee.getBuildings().size();
        return new EmployeeDto(
                employee.getId(),
                company.getId(),
                company.getName(),
                employee.getFirstName(),
                employee.getLastName(),
                employee.getBirthDate(),
                employee.getPhone(),
                employee.getEmail(),
                employee.getIsActive(),
                buildingCount);
    }

    private void validateEmployeeDetails(
            String firstName,
            String lastName,
            LocalDate birthDate,
            String phone,
            String email) {
        requireText(firstName, "First name", 30);
        requireText(lastName, "Last name", 30);
        requireText(phone, "Phone", 20);
        requireText(email, "Email", 30);
        if (birthDate == null) {
            throw new IllegalArgumentException("Birth date is required.");
        }
        if (birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }
    }

    private void requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        if (value.trim().length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " must be at most " + maxLength + " characters.");
        }
    }

    private void requireId(Long id, String fieldName) {
        if (id == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }
}
