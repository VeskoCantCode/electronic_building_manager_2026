package org.informatics.ui;

import org.informatics.dto.CompanyDto;
import org.informatics.service.CompanyService;

import java.util.List;

public class CompanyMenu {
    private final CompanyService companyService;
    private final ConsoleInput input;

    public CompanyMenu(CompanyService companyService, ConsoleInput input) {
        this.companyService = companyService;
        this.input = input;
    }

    public void show() {
        while (true) {
            input.printHeader("Manage Companies");
            System.out.println("1. Create company");
            System.out.println("2. List all companies");
            System.out.println("3. Update company");
            System.out.println("4. Delete company");
            System.out.println("5. Sort companies by collected revenue");
            System.out.println("0. Back to Main Menu");

            int choice = input.readInt("Select option");
            if (choice == 0) {
                return;
            }

            ConsoleApplication.executeSafely(() -> {
                switch (choice) {
                    case 1 -> createCompany();
                    case 2 -> ConsoleFormatter.printCompanies(companyService.getAllCompanies());
                    case 3 -> updateCompany();
                    case 4 -> deleteCompany();
                    case 5 -> ConsoleFormatter.printCompanies(companyService.getCompaniesSortedByRevenue());
                    default -> System.out.println("Invalid option. Please try again.");
                }
            });
        }
    }

    private void createCompany() {
        String name = input.readRequiredString("Company name");
        String address = input.readRequiredString("Address");
        String phone = input.readRequiredString("Phone");
        String email = input.readRequiredString("Email");
        Long id = companyService.createCompany(name, address, phone, email);
        System.out.println("Company created with ID: " + id);
    }

    private void updateCompany() {
        printCompanyChoices();
        Long id = input.readLong("Company ID");
        String name = input.readRequiredString("New name");
        String address = input.readRequiredString("New address");
        String phone = input.readRequiredString("New phone");
        String email = input.readRequiredString("New email");
        companyService.updateCompany(id, name, address, phone, email);
        System.out.println("Company updated.");
    }

    private void deleteCompany() {
        printCompanyChoices();
        Long id = input.readLong("Company ID to delete");
        companyService.deleteCompany(id);
        System.out.println("Company deleted.");
    }

    private void printCompanyChoices() {
        List<CompanyDto> companies = companyService.getAllCompanies();
        if (companies.isEmpty()) {
            System.out.println("No companies found.");
            return;
        }
        System.out.println("Available companies:");
        for (CompanyDto company : companies) {
            System.out.printf("  [%d] %s (employees: %d, buildings: %d, revenue: %s)%n",
                    company.getId(),
                    company.getName(),
                    company.getEmployeeCount(),
                    company.getBuildingCount(),
                    company.getCollectedRevenue());
        }
    }
}
