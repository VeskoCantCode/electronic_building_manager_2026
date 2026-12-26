package org.informatics.ui;

import org.informatics.dto.ApartmentDto;
import org.informatics.dto.BuildingDto;
import org.informatics.dto.CompanyDto;
import org.informatics.dto.EmployeeDto;
import org.informatics.dto.MonthlyFeeBreakdownDto;
import org.informatics.dto.MonthlyPaymentDto;
import org.informatics.dto.ResidentDto;

import java.util.List;

public final class ConsoleFormatter {
    private ConsoleFormatter() {
    }

    public static String formatCompany(CompanyDto c) {
        return String.format(
                "#%d | %s%n"
                        + "    Address: %s | Phone: %s | Email: %s%n"
                        + "    Employees: %d | Buildings: %d | Collected Revenue: %s",
                c.getId(),
                c.getName(),
                c.getAddress(),
                c.getPhone(),
                c.getEmail(),
                c.getEmployeeCount(),
                c.getBuildingCount(),
                c.getCollectedRevenue());
    }

    public static String formatEmployee(EmployeeDto e) {
        String status = Boolean.TRUE.equals(e.getIsActive()) ? "ACTIVE" : "INACTIVE";
        return String.format(
                "#%d | %s %s [%s]%n"
                        + "    Company: %s (#%d) | Serviced Buildings: %d%n"
                        + "    Born: %s | Phone: %s | Email: %s",
                e.getId(),
                e.getFirstName(),
                e.getLastName(),
                status,
                e.getCompanyName(),
                e.getCompanyId(),
                e.getBuildingCount(),
                e.getBirthDate(),
                e.getPhone(),
                e.getEmail());
    }

    public static String formatBuilding(BuildingDto b) {
        String status = Boolean.TRUE.equals(b.getIsActive()) ? "ACTIVE" : "INACTIVE";
        return String.format(
                "#%d | %s [%s]%n"
                        + "    Company: %s | Employee: %s %s%n"
                        + "    Floors: %d | Apartments: %d (Apt Area: %s sq.m, Common Area: %s sq.m)%n"
                        + "    Rates: %s/sq.m | Resident: %s | Pet: %s",
                b.getId(),
                b.getAddress(),
                status,
                b.getCompanyName(),
                b.getEmployeeFirstName(),
                b.getEmployeeLastName(),
                b.getFloors(),
                b.getApartmentCount(),
                b.getTotalApartmentArea(),
                b.getCommonArea(),
                b.getPricePerSquareMeter(),
                b.getResidentFee(),
                b.getPetFee());
    }

    public static String formatApartment(ApartmentDto a) {
        String availability = Boolean.TRUE.equals(a.getIsAvailable()) ? "Available" : "Occupied";
        return String.format(
                "#%d | Apt %s (Floor %d) - %s [%s]%n"
                        + "    Owner: %s | Area: %s sq.m | Pets: %d | Residents: %d",
                a.getId(),
                a.getApartmentNumber(),
                a.getFloor(),
                a.getBuildingAddress(),
                availability,
                a.getOwnerName(),
                a.getArea(),
                a.getPetCount(),
                a.getResidentCount());
    }

    public static String formatResident(ResidentDto r) {
        String elevator = Boolean.TRUE.equals(r.getUsesElevator()) ? "Yes" : "No";
        return String.format(
                "#%d | %s %s %s (Age: %d, Born: %s)%n"
                        + "    Location: Apt %s @ %s | Uses Elevator: %s",
                r.getId(),
                r.getFirstName(),
                r.getMiddleName(),
                r.getLastName(),
                r.getAge(),
                r.getBirthDate(),
                r.getApartmentNumber(),
                r.getBuildingAddress(),
                elevator);
    }

    public static String formatMonthlyPayment(MonthlyPaymentDto p) {
        String month = String.format("%d-%02d", p.getChargeMonth().getYear(), p.getChargeMonth().getMonthValue());
        String statusLine;
        if (p.isPaid()) {
            statusLine = String.format("PAID on %s via %s (by %s %s)",
                    p.getPaymentDate(),
                    p.getPaymentMethod(),
                    p.getEmployeeFirstName(),
                    p.getEmployeeLastName());
        } else {
            statusLine = "UNPAID";
        }
        return String.format(
                "#%d | %s | Amount: %s | %s%n"
                        + "    Apt %s @ %s (%s)",
                p.getId(),
                month,
                p.getTotalAmount(),
                statusLine,
                p.getApartmentNumber(),
                p.getBuildingAddress(),
                p.getCompanyName());
    }

    public static String formatFeeBreakdown(MonthlyFeeBreakdownDto f) {
        String month = String.format("%d-%02d", f.getChargeMonth().getYear(), f.getChargeMonth().getMonthValue());
        return String.format(
                "Fee Breakdown for Apt %s @ %s (%s):%n"
                        + "    Area fee:     %s sq.m x %s = %s%n"
                        + "    Resident fee: %d eligible resident(s) (>7 yrs & elevator) x %s = %s%n"
                        + "    Pet fee:      %d pet(s) x %s = %s%n"
                        + "    Total:        %s",
                f.getApartmentNumber(),
                f.getBuildingAddress(),
                month,
                f.getApartmentArea(),
                f.getPricePerSquareMeter(),
                f.getAreaFee(),
                f.getEligibleResidentCount(),
                f.getResidentFeeRate(),
                f.getResidentsFee(),
                f.getPetCount(),
                f.getPetFeeRate(),
                f.getPetsFee(),
                f.getTotalAmount());
    }

    public static void printCompanies(List<CompanyDto> companies) {
        if (companies.isEmpty()) {
            System.out.println("No companies found.");
            return;
        }
        System.out.println("Total companies: " + companies.size());
        for (CompanyDto company : companies) {
            System.out.println(formatCompany(company));
            System.out.println();
        }
    }

    public static void printEmployees(List<EmployeeDto> employees) {
        if (employees.isEmpty()) {
            System.out.println("No employees found.");
            return;
        }
        System.out.println("Total employees: " + employees.size());
        for (EmployeeDto employee : employees) {
            System.out.println(formatEmployee(employee));
            System.out.println();
        }
    }

    public static void printBuildings(List<BuildingDto> buildings) {
        if (buildings.isEmpty()) {
            System.out.println("No buildings found.");
            return;
        }
        System.out.println("Total buildings: " + buildings.size());
        for (BuildingDto building : buildings) {
            System.out.println(formatBuilding(building));
            System.out.println();
        }
    }

    public static void printApartments(List<ApartmentDto> apartments) {
        if (apartments.isEmpty()) {
            System.out.println("No apartments found.");
            return;
        }
        System.out.println("Total apartments: " + apartments.size());
        for (ApartmentDto apartment : apartments) {
            System.out.println(formatApartment(apartment));
            System.out.println();
        }
    }

    public static void printResidents(List<ResidentDto> residents) {
        if (residents.isEmpty()) {
            System.out.println("No residents found.");
            return;
        }
        System.out.println("Total residents: " + residents.size());
        for (ResidentDto resident : residents) {
            System.out.println(formatResident(resident));
            System.out.println();
        }
    }

    public static void printMonthlyPayments(List<MonthlyPaymentDto> payments) {
        if (payments.isEmpty()) {
            System.out.println("No monthly payments found.");
            return;
        }
        System.out.println("Total records: " + payments.size());
        for (MonthlyPaymentDto payment : payments) {
            System.out.println(formatMonthlyPayment(payment));
            System.out.println();
        }
    }
}
