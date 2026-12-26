package org.informatics.ui;

import jakarta.validation.ConstraintViolationException;
import org.informatics.demo.SampleDataSeeder;
import org.informatics.exception.PaymentExportException;
import org.informatics.service.ApartmentService;
import org.informatics.service.BuildingService;
import org.informatics.service.CompanyService;
import org.informatics.service.EmployeeService;
import org.informatics.service.MonthlyPaymentService;
import org.informatics.service.ReportService;
import org.informatics.service.ResidentService;

import java.util.Scanner;

public class ConsoleApplication {
    private final ConsoleInput input;
    private final CompanyMenu companyMenu;
    private final EmployeeMenu employeeMenu;
    private final BuildingMenu buildingMenu;
    private final ApartmentMenu apartmentMenu;
    private final ResidentMenu residentMenu;
    private final MonthlyPaymentMenu monthlyPaymentMenu;
    private final ReportMenu reportMenu;
    private final SampleDataSeeder sampleDataSeeder;

    public ConsoleApplication(
            CompanyService companyService,
            EmployeeService employeeService,
            BuildingService buildingService,
            ApartmentService apartmentService,
            ResidentService residentService,
            MonthlyPaymentService monthlyPaymentService,
            ReportService reportService,
            SampleDataSeeder sampleDataSeeder,
            Scanner scanner) {
        this.input = new ConsoleInput(scanner);
        this.companyMenu = new CompanyMenu(companyService, input);
        this.employeeMenu = new EmployeeMenu(employeeService, companyService, input);
        this.buildingMenu = new BuildingMenu(buildingService, companyService, input);
        this.apartmentMenu = new ApartmentMenu(apartmentService, buildingService, input);
        this.residentMenu = new ResidentMenu(residentService, apartmentService, buildingService, input);
        this.monthlyPaymentMenu = new MonthlyPaymentMenu(
                monthlyPaymentService, apartmentService, buildingService, employeeService, input);
        this.reportMenu = new ReportMenu(
                reportService, companyService, buildingService, input);
        this.sampleDataSeeder = sampleDataSeeder;
    }

    public void start() {
        System.out.println("Welcome to Electronic Building Manager!");
        while (true) {
            input.printHeader("Electronic Building Manager - Main Menu");
            System.out.println("1. Manage Companies");
            System.out.println("2. Manage Employees");
            System.out.println("3. Manage Buildings");
            System.out.println("4. Manage Apartments");
            System.out.println("5. Manage Residents");
            System.out.println("6. Monthly Fees & Payments");
            System.out.println("7. Reports & Summaries");
            System.out.println("8. Load Demo / Sample Data (for presentation)");
            System.out.println("0. Exit");

            int choice = input.readInt("Select option");
            switch (choice) {
                case 1 -> companyMenu.show();
                case 2 -> employeeMenu.show();
                case 3 -> buildingMenu.show();
                case 4 -> apartmentMenu.show();
                case 5 -> residentMenu.show();
                case 6 -> monthlyPaymentMenu.show();
                case 7 -> reportMenu.show();
                case 8 -> executeSafely(sampleDataSeeder::seedDemoData);
                case 0 -> {
                    System.out.println("Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid option. Please try again.");
            }
        }
    }

    static void executeSafely(Runnable action) {
        try {
            action.run();
        } catch (PaymentExportException e) {
            System.out.println("WARNING: " + e.getMessage());
        } catch (ConstraintViolationException e) {
            System.out.println("Validation error:");
            e.getConstraintViolations().forEach(v ->
                    System.out.println("  - " + v.getPropertyPath() + ": " + v.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("Operation failed: " + e.getMessage());
        }
    }
}
