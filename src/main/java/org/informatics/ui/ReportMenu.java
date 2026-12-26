package org.informatics.ui;

import org.informatics.dto.BuildingApartmentsReportDto;
import org.informatics.dto.BuildingResidentsReportDto;
import org.informatics.dto.EmployeeBuildingsReportDto;
import org.informatics.dto.PaymentSummaryReportDto;
import org.informatics.service.BuildingService;
import org.informatics.service.CompanyService;
import org.informatics.service.ReportService;

import java.util.List;

public class ReportMenu {
    private final ReportService reportService;
    private final CompanyService companyService;
    private final BuildingService buildingService;
    private final ConsoleInput input;

    public ReportMenu(
            ReportService reportService,
            CompanyService companyService,
            BuildingService buildingService,
            ConsoleInput input) {
        this.reportService = reportService;
        this.companyService = companyService;
        this.buildingService = buildingService;
        this.input = input;
    }

    public void show() {
        while (true) {
            input.printHeader("Reports & Summaries (Req 9a-9e)");
            System.out.println("1. [9a] Serviced buildings per employee in a company");
            System.out.println("2. [9b] Apartments in a building (count & list)");
            System.out.println("3. [9c] Residents in a building (count & list)");
            System.out.println("4. [9d] Due (unpaid) amounts report");
            System.out.println("5. [9e] Paid amounts report");
            System.out.println("0. Back to Main Menu");

            int choice = input.readInt("Select option");
            if (choice == 0) {
                return;
            }

            ConsoleApplication.executeSafely(() -> {
                switch (choice) {
                    case 1 -> showServicedBuildingsReport();
                    case 2 -> showApartmentsReport();
                    case 3 -> showResidentsReport();
                    case 4 -> showPaymentsReport(false);
                    case 5 -> showPaymentsReport(true);
                    default -> System.out.println("Invalid option. Please try again.");
                }
            });
        }
    }

    private void showServicedBuildingsReport() {
        printCompanyChoices();
        Long companyId = input.readLong("Company ID");
        List<EmployeeBuildingsReportDto> report = reportService.getServicedBuildingsByCompany(companyId);
        if (report.isEmpty()) {
            System.out.println("No employees found in this company.");
            return;
        }
        for (EmployeeBuildingsReportDto row : report) {
            input.printDivider();
            System.out.printf("Employee #%d | %s %s (%s) — Serviced buildings: %d%n",
                    row.getEmployeeId(),
                    row.getEmployeeFirstName(),
                    row.getEmployeeLastName(),
                    row.getCompanyName(),
                    row.getBuildingCount());
            if (row.getBuildings().isEmpty()) {
                System.out.println("  (none)");
            } else {
                row.getBuildings().forEach(b -> System.out.println(indent(ConsoleFormatter.formatBuilding(b))));
            }
        }
    }

    private void showApartmentsReport() {
        printBuildingChoices();
        Long buildingId = input.readLong("Building ID");
        BuildingApartmentsReportDto report = reportService.getApartmentsReportByBuilding(buildingId);
        System.out.printf("Building #%d | %s — Total apartments: %d%n",
                report.getBuildingId(), report.getBuildingAddress(), report.getApartmentCount());
        if (report.getApartments().isEmpty()) {
            System.out.println("  (none)");
        } else {
            report.getApartments().forEach(a -> System.out.println(indent(ConsoleFormatter.formatApartment(a))));
        }
    }

    private void showResidentsReport() {
        printBuildingChoices();
        Long buildingId = input.readLong("Building ID");
        BuildingResidentsReportDto report = reportService.getResidentsReportByBuilding(buildingId);
        System.out.printf("Building #%d | %s — Total residents: %d%n",
                report.getBuildingId(), report.getBuildingAddress(), report.getResidentCount());
        if (report.getResidents().isEmpty()) {
            System.out.println("  (none)");
        } else {
            report.getResidents().forEach(r -> System.out.println(indent(ConsoleFormatter.formatResident(r))));
        }
    }

    private void showPaymentsReport(boolean paid) {
        String label = paid ? "Paid" : "Due (Unpaid)";
        System.out.println(label + " amounts report by:");
        System.out.println("  1. Company (all companies)");
        System.out.println("  2. Building (all buildings)");
        System.out.println("  3. Employee (all employees)");

        int scope = input.readInt("Choice");
        switch (scope) {
            case 1 -> printPaymentSummaries(label, paid
                    ? reportService.getPaidPaymentsReportForAllCompanies()
                    : reportService.getDuePaymentsReportForAllCompanies());
            case 2 -> printPaymentSummaries(label, paid
                    ? reportService.getPaidPaymentsReportForAllBuildings()
                    : reportService.getDuePaymentsReportForAllBuildings());
            case 3 -> printPaymentSummaries(label, paid
                    ? reportService.getPaidPaymentsReportForAllEmployees()
                    : reportService.getDuePaymentsReportForAllEmployees());
            default -> System.out.println("Invalid choice.");
        }
    }

    private void printPaymentSummaries(String label, List<PaymentSummaryReportDto> reports) {
        if (reports.isEmpty()) {
            System.out.println("No records found.");
            return;
        }
        for (PaymentSummaryReportDto report : reports) {
            input.printDivider();
            System.out.printf("%s Summary — #%d %s | Count: %d | Total: %s%n",
                    label,
                    report.getEntityId(),
                    report.getEntityName(),
                    report.getPaymentCount(),
                    report.getTotalAmount());
            if (report.getPayments().isEmpty()) {
                System.out.println("  (none)");
            } else {
                report.getPayments().forEach(p -> System.out.println(indent(ConsoleFormatter.formatMonthlyPayment(p))));
            }
        }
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

    private String indent(String block) {
        return "  " + block.replace(System.lineSeparator(), System.lineSeparator() + "  ");
    }
}
