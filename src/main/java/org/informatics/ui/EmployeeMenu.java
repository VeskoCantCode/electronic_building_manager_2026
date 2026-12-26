package org.informatics.ui;

import org.informatics.dto.EmployeeDto;
import org.informatics.service.CompanyService;
import org.informatics.service.EmployeeService;

import java.time.LocalDate;
import java.util.List;

public class EmployeeMenu {
    private final EmployeeService employeeService;
    private final CompanyService companyService;
    private final ConsoleInput input;

    public EmployeeMenu(EmployeeService employeeService, CompanyService companyService, ConsoleInput input) {
        this.employeeService = employeeService;
        this.companyService = companyService;
        this.input = input;
    }

    public void show() {
        while (true) {
            input.printHeader("Manage Employees");
            System.out.println("1. Create employee");
            System.out.println("2. List all employees");
            System.out.println("3. Update employee (including active status)");
            System.out.println("4. Delete employee");
            System.out.println("5. Sort company employees by name");
            System.out.println("6. Sort company employees by serviced building count");
            System.out.println("0. Back to Main Menu");

            int choice = input.readInt("Select option");
            if (choice == 0) {
                return;
            }

            ConsoleApplication.executeSafely(() -> {
                switch (choice) {
                    case 1 -> createEmployee();
                    case 2 -> ConsoleFormatter.printEmployees(employeeService.getAllEmployees());
                    case 3 -> updateEmployee();
                    case 4 -> deleteEmployee();
                    case 5 -> listSortedByCompany(true);
                    case 6 -> listSortedByCompany(false);
                    default -> System.out.println("Invalid option. Please try again.");
                }
            });
        }
    }

    private void createEmployee() {
        printCompanyChoices();
        Long companyId = input.readLong("Company ID");
        String firstName = input.readRequiredString("First name");
        String lastName = input.readRequiredString("Last name");
        LocalDate birthDate = input.readLocalDate("Birth date");
        String phone = input.readRequiredString("Phone");
        String email = input.readRequiredString("Email");
        Long id = employeeService.createEmployee(companyId, firstName, lastName, birthDate, phone, email);
        System.out.println("Employee created with ID: " + id);
    }

    private void updateEmployee() {
        printEmployeeChoices();
        Long id = input.readLong("Employee ID");
        String firstName = input.readRequiredString("First name");
        String lastName = input.readRequiredString("Last name");
        LocalDate birthDate = input.readLocalDate("Birth date");
        String phone = input.readRequiredString("Phone");
        String email = input.readRequiredString("Email");
        boolean isActive = input.readBoolean("Is active? (setting 'n' redistributes assigned buildings)");
        employeeService.updateEmployee(id, firstName, lastName, birthDate, phone, email, isActive);
        System.out.println("Employee updated.");
    }

    private void deleteEmployee() {
        printEmployeeChoices();
        Long id = input.readLong("Employee ID to delete");
        employeeService.deleteEmployee(id);
        System.out.println("Employee deleted (any serviced buildings were redistributed).");
    }

    private void listSortedByCompany(boolean byName) {
        printCompanyChoices();
        Long companyId = input.readLong("Company ID");
        List<EmployeeDto> employees = byName
                ? employeeService.getEmployeesByCompanySortedByName(companyId)
                : employeeService.getEmployeesByCompanySortedByBuildingCount(companyId);
        ConsoleFormatter.printEmployees(employees);
    }

    private void printCompanyChoices() {
        var companies = companyService.getAllCompanies();
        if (companies.isEmpty()) {
            System.out.println("No companies found.");
            return;
        }
        System.out.println("Available companies:");
        companies.forEach(c -> System.out.printf("  [%d] %s%n", c.getId(), c.getName()));
    }

    private void printEmployeeChoices() {
        List<EmployeeDto> employees = employeeService.getAllEmployees();
        if (employees.isEmpty()) {
            System.out.println("No employees found.");
            return;
        }
        System.out.println("Available employees:");
        for (EmployeeDto employee : employees) {
            System.out.printf("  [%d] %s %s (%s, active: %s, buildings: %d)%n",
                    employee.getId(),
                    employee.getFirstName(),
                    employee.getLastName(),
                    employee.getCompanyName(),
                    employee.getIsActive(),
                    employee.getBuildingCount());
        }
    }
}
