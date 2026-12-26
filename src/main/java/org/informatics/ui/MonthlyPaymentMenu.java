package org.informatics.ui;

import org.informatics.data.PaymentMethod;
import org.informatics.dto.MonthlyFeeBreakdownDto;
import org.informatics.dto.MonthlyPaymentDto;
import org.informatics.service.ApartmentService;
import org.informatics.service.BuildingService;
import org.informatics.service.EmployeeService;
import org.informatics.service.MonthlyPaymentService;

import java.time.LocalDate;
import java.util.List;

public class MonthlyPaymentMenu {
    private final MonthlyPaymentService monthlyPaymentService;
    private final ApartmentService apartmentService;
    private final BuildingService buildingService;
    private final EmployeeService employeeService;
    private final ConsoleInput input;

    public MonthlyPaymentMenu(
            MonthlyPaymentService monthlyPaymentService,
            ApartmentService apartmentService,
            BuildingService buildingService,
            EmployeeService employeeService,
            ConsoleInput input) {
        this.monthlyPaymentService = monthlyPaymentService;
        this.apartmentService = apartmentService;
        this.buildingService = buildingService;
        this.employeeService = employeeService;
        this.input = input;
    }

    public void show() {
        while (true) {
            input.printHeader("Monthly Fees & Payments");
            System.out.println("1. Preview calculated monthly fee for an apartment");
            System.out.println("2. Generate monthly fees for an entire building");
            System.out.println("3. Create monthly fee for an apartment (auto-calculated)");
            System.out.println("4. Register payment (marks paid + exports to CSV)");
            System.out.println("5. List all monthly payments");
            System.out.println("0. Back to Main Menu");

            int choice = input.readInt("Select option");
            if (choice == 0) {
                return;
            }

            ConsoleApplication.executeSafely(() -> {
                switch (choice) {
                    case 1 -> previewFee();
                    case 2 -> generateForBuilding();
                    case 3 -> createCalculatedFee();
                    case 4 -> registerPayment();
                    case 5 -> ConsoleFormatter.printMonthlyPayments(monthlyPaymentService.getAllMonthlyPayments());
                    default -> System.out.println("Invalid option. Please try again.");
                }
            });
        }
    }

    private void previewFee() {
        printApartmentChoices();
        Long apartmentId = input.readLong("Apartment ID");
        LocalDate chargeMonth = input.readLocalDate("Billing month");
        MonthlyFeeBreakdownDto breakdown = monthlyPaymentService.calculateMonthlyFeeBreakdown(apartmentId, chargeMonth);
        System.out.println(ConsoleFormatter.formatFeeBreakdown(breakdown));
    }

    private void generateForBuilding() {
        printBuildingChoices();
        Long buildingId = input.readLong("Building ID");
        LocalDate chargeMonth = input.readLocalDate("Billing month");
        List<MonthlyPaymentDto> created = monthlyPaymentService.generateMonthlyFeesForBuilding(buildingId, chargeMonth);
        System.out.println("Generated " + created.size() + " new monthly fee(s).");
        for (MonthlyPaymentDto payment : created) {
            System.out.println(ConsoleFormatter.formatMonthlyPayment(payment));
            System.out.println();
        }
    }

    private void createCalculatedFee() {
        printApartmentChoices();
        Long apartmentId = input.readLong("Apartment ID");
        LocalDate chargeMonth = input.readLocalDate("Billing month");
        Long id = monthlyPaymentService.createMonthlyPayment(apartmentId, chargeMonth);
        MonthlyFeeBreakdownDto breakdown = monthlyPaymentService.calculateMonthlyFeeBreakdown(apartmentId, chargeMonth);
        System.out.println("Monthly fee created with ID: " + id);
        System.out.println(ConsoleFormatter.formatFeeBreakdown(breakdown));
    }

    private void registerPayment() {
        List<MonthlyPaymentDto> unpaid = monthlyPaymentService.getUnpaidMonthlyPayments();
        if (unpaid.isEmpty()) {
            System.out.println("No unpaid monthly fees available.");
            return;
        }
        System.out.println("Unpaid monthly fees:");
        unpaid.forEach(this::printPaymentSummaryLine);

        Long paymentId = input.readLong("Monthly Payment ID");
        printEmployeeChoices();
        Long employeeId = input.readLong("Employee ID (who processes payment)");
        LocalDate paymentDate = input.readLocalDate("Payment date");
        PaymentMethod method = input.readPaymentMethod();

        monthlyPaymentService.registerPayment(paymentId, employeeId, paymentDate, method);
        System.out.println("Payment registered successfully and exported to CSV.");
    }

    private void printBuildingChoices() {
        var buildings = buildingService.getAllBuildings();
        if (buildings.isEmpty()) {
            System.out.println("No buildings found.");
            return;
        }
        System.out.println("Available buildings:");
        buildings.forEach(b -> System.out.printf("  [%d] %s (%s)%n",
                b.getId(), b.getAddress(), b.getCompanyName()));
    }

    private void printApartmentChoices() {
        var apartments = apartmentService.getAllApartments();
        if (apartments.isEmpty()) {
            System.out.println("No apartments found.");
            return;
        }
        System.out.println("Available apartments:");
        apartments.forEach(a -> System.out.printf("  [%d] Apt %s @ %s (owner: %s)%n",
                a.getId(), a.getApartmentNumber(), a.getBuildingAddress(), a.getOwnerName()));
    }

    private void printEmployeeChoices() {
        var employees = employeeService.getAllEmployees();
        if (employees.isEmpty()) {
            System.out.println("No employees found.");
            return;
        }
        System.out.println("Available employees:");
        employees.forEach(e -> System.out.printf("  [%d] %s %s (%s, active: %s)%n",
                e.getId(), e.getFirstName(), e.getLastName(), e.getCompanyName(), e.getIsActive()));
    }

    private void printPaymentSummaryLine(MonthlyPaymentDto payment) {
        System.out.printf("  [%d] %s | Apt %s @ %s (%s) | amount: %s%n",
                payment.getId(),
                payment.getChargeMonth(),
                payment.getApartmentNumber(),
                payment.getBuildingAddress(),
                payment.getCompanyName(),
                payment.getTotalAmount());
    }
}
