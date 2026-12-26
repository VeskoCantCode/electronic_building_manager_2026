package org.informatics.service;

import org.informatics.data.PaymentMethod;
import org.informatics.demo.SampleDataSeeder;
import org.informatics.dto.BuildingApartmentsReportDto;
import org.informatics.dto.BuildingDto;
import org.informatics.dto.BuildingResidentsReportDto;
import org.informatics.dto.CompanyDto;
import org.informatics.dto.EmployeeBuildingsReportDto;
import org.informatics.dto.EmployeeDto;
import org.informatics.dto.MonthlyFeeBreakdownDto;
import org.informatics.dto.MonthlyPaymentDto;
import org.informatics.dto.PaymentSummaryReportDto;
import org.informatics.dto.ResidentDto;
import org.informatics.exception.PaymentExportException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildingManagerServiceTest {

    @Test
    void buildingAutoAssignmentAndEmployeeRedistributionWorkCorrectly(@TempDir Path tempDir) {
        InMemoryTestFixture fixture = new InMemoryTestFixture(tempDir.resolve("paid_fees.csv"));

        Long companyId = fixture.companyService.createCompany(
                "HomeCare", "10 Main St", "+359888100001", "info@homecare.bg");
        assertEquals("HomeCare", fixture.companyService.getCompany(companyId).getName());

        // Cannot create a building before any active employee exists.
        assertThrows(IllegalStateException.class, () -> fixture.buildingService.createBuilding(
                companyId, "Building 1", 5, new BigDecimal("50.00"),
                new BigDecimal("1.50"), new BigDecimal("10.00"), new BigDecimal("5.00")));

        Long emp1 = fixture.employeeService.createEmployee(
                companyId, "Boris", "Zlatev", LocalDate.of(1985, 3, 10), "+3598881", "boris@homecare.bg");
        assertEquals("Boris", fixture.employeeService.getEmployee(emp1).getFirstName());
        Long emp2 = fixture.employeeService.createEmployee(
                companyId, "Anna", "Angelova", LocalDate.of(1992, 7, 20), "+3598882", "anna@homecare.bg");

        Long b1 = fixture.buildingService.createBuilding(
                companyId, "Building 1", 5, new BigDecimal("50.00"),
                new BigDecimal("1.50"), new BigDecimal("10.00"), new BigDecimal("5.00"));
        Long b2 = fixture.buildingService.createBuilding(
                companyId, "Building 2", 4, new BigDecimal("40.00"),
                new BigDecimal("1.50"), new BigDecimal("10.00"), new BigDecimal("5.00"));
        Long b3 = fixture.buildingService.createBuilding(
                companyId, "Building 3", 6, new BigDecimal("60.00"),
                new BigDecimal("1.50"), new BigDecimal("10.00"), new BigDecimal("5.00"));

        // Tie on 0 buildings breaks by lower ID -> b1 to emp1, b2 to emp2, b3 to emp1.
        assertEquals(emp1, fixture.buildingService.getBuilding(b1).getEmployeeId());
        assertEquals(emp2, fixture.buildingService.getBuilding(b2).getEmployeeId());
        assertEquals(emp1, fixture.buildingService.getBuilding(b3).getEmployeeId());

        // Sorting employees by name and by building count (Req 8b).
        List<EmployeeDto> byName = fixture.employeeService.getEmployeesByCompanySortedByName(companyId);
        assertEquals(List.of(emp2, emp1), byName.stream().map(EmployeeDto::getId).toList());

        List<EmployeeDto> byCount = fixture.employeeService.getEmployeesByCompanySortedByBuildingCount(companyId);
        assertEquals(List.of(emp1, emp2), byCount.stream().map(EmployeeDto::getId).toList());
        assertEquals(2, byCount.get(0).getBuildingCount());
        assertEquals(1, byCount.get(1).getBuildingCount());

        // Deactivating emp1 redistributes b1 and b3 to emp2.
        fixture.employeeService.updateEmployee(
                emp1, "Boris", "Zlatev", LocalDate.of(1985, 3, 10), "+3598881", "boris@homecare.bg", false);
        assertEquals(0, fixture.buildingService.getBuildingsByEmployee(emp1).size());
        assertEquals(3, fixture.buildingService.getBuildingsByEmployee(emp2).size());

        // Deleting emp2 fails because no other active employee can take the buildings.
        assertThrows(IllegalStateException.class, () -> fixture.employeeService.deleteEmployee(emp2));

        // Company cannot be deleted while employees/buildings exist.
        assertThrows(IllegalStateException.class, () -> fixture.companyService.deleteCompany(companyId));

        assertEquals(fixture.sessionsOpened.get(), fixture.sessionsClosed.get());
    }

    @Test
    void apartmentFloorAndUniqueNumberGuardsAndResidentSorting(@TempDir Path tempDir) {
        InMemoryTestFixture fixture = new InMemoryTestFixture(tempDir.resolve("paid_fees.csv"));

        Long companyId = fixture.companyService.createCompany(
                "HomeCare", "10 Main St", "+359888100001", "info@homecare.bg");
        assertEquals("HomeCare", fixture.companyService.getCompany(companyId).getName());
        fixture.employeeService.createEmployee(
                companyId, "Ivan", "Petrov", LocalDate.of(1990, 1, 1), "+3598881", "ivan@homecare.bg");
        Long buildingId = fixture.buildingService.createBuilding(
                companyId, "Building A", 4, new BigDecimal("50.00"),
                new BigDecimal("2.00"), new BigDecimal("10.00"), new BigDecimal("5.00"));

        // Floor exceeding building floors is rejected.
        assertThrows(IllegalArgumentException.class, () -> fixture.apartmentService.createApartment(
                buildingId, "Owner 1", "A1", 5, new BigDecimal("70.00"), 0, true));

        Long apt1 = fixture.apartmentService.createApartment(
                buildingId, "Owner 1", "A1", 4, new BigDecimal("70.00"), 1, false);
        assertEquals("A1", fixture.apartmentService.getApartment(apt1).getApartmentNumber());

        // Duplicate apartment number (case-insensitive) in the same building is rejected.
        assertThrows(IllegalStateException.class, () -> fixture.apartmentService.createApartment(
                buildingId, "Owner 2", "a1", 2, new BigDecimal("60.00"), 0, false));

        // Reducing building floors below an existing apartment's floor (4 -> 3) is rejected.
        assertThrows(IllegalStateException.class, () -> fixture.buildingService.updateBuilding(
                buildingId, "Building A", 3, new BigDecimal("50.00"),
                new BigDecimal("2.00"), new BigDecimal("10.00"), new BigDecimal("5.00"), true));

        // Updating apartment keeping its own number succeeds.
        fixture.apartmentService.updateApartment(apt1, "Owner 1 Updated", "A1", 3, new BigDecimal("72.00"), 1, false);
        fixture.buildingService.updateBuilding(
                buildingId, "Building A", 3, new BigDecimal("50.00"),
                new BigDecimal("2.00"), new BigDecimal("10.00"), new BigDecimal("5.00"), true);

        Long apt2 = fixture.apartmentService.createApartment(
                buildingId, "Owner 2", "A2", 1, new BigDecimal("55.00"), 0, false);

        Long rOld = fixture.residentService.createResident(
                apt1, "Georgi", "Petrov", "Stoyanov", LocalDate.of(1975, 5, 1), true);
        assertEquals("Stoyanov", fixture.residentService.getResident(rOld).getLastName());
        Long rYoung = fixture.residentService.createResident(
                apt2, "Elena", "Georgieva", "Angelova", LocalDate.of(2020, 8, 15), true);
        Long rMid = fixture.residentService.createResident(
                apt1, "Dimitar", "Ivanov", "Marinov", LocalDate.of(1995, 2, 10), false);

        // Sorting residents in building by name and by age (Req 8c).
        List<ResidentDto> byName = fixture.residentService.getResidentsByBuildingSortedByName(buildingId);
        assertEquals(List.of(rYoung, rMid, rOld), byName.stream().map(ResidentDto::getId).toList());

        List<ResidentDto> byAge = fixture.residentService.getResidentsByBuildingSortedByAge(buildingId);
        assertEquals(List.of(rYoung, rMid, rOld), byAge.stream().map(ResidentDto::getId).toList());

        // Apartment cannot be deleted while residents live in it.
        assertThrows(IllegalStateException.class, () -> fixture.apartmentService.deleteApartment(apt1));

        // Reassigning resident works.
        fixture.residentService.assignResidentToApartment(rMid, apt2);
        assertEquals(1, fixture.residentService.getResidentsByApartment(apt1).size());
        assertEquals(2, fixture.residentService.getResidentsByApartment(apt2).size());

        assertEquals(fixture.sessionsOpened.get(), fixture.sessionsClosed.get());
    }

    @Test
    void monthlyFeeCalculationDuplicateGuardPaymentRegistrationAndCsvExport(@TempDir Path tempDir) throws IOException {
        Path csvPath = tempDir.resolve("paid_fees.csv");
        InMemoryTestFixture fixture = new InMemoryTestFixture(csvPath);

        Long compA = fixture.companyService.createCompany(
                "Alpha", "1 Alpha St", "+359888001", "a@alpha.bg");
        Long compB = fixture.companyService.createCompany(
                "Beta", "2 Beta St", "+359888002", "b@beta.bg");

        Long empA = fixture.employeeService.createEmployee(
                compA, "Ivan", "Petrov", LocalDate.of(1990, 1, 1), "+359111", "ivan@alpha.bg");
        Long empB = fixture.employeeService.createEmployee(
                compB, "Petar", "Todorov", LocalDate.of(1991, 2, 2), "+359222", "petar@beta.bg");

        // Rates: 2.00 / sq.m, 10.00 / eligible resident, 5.00 / pet
        Long buildingId = fixture.buildingService.createBuilding(
                compA, "15 Central Ave", 5, new BigDecimal("100.00"),
                new BigDecimal("2.00"), new BigDecimal("10.00"), new BigDecimal("5.00"));

        // Area 80.50 -> 161.00; 2 pets -> 10.00
        Long apt1 = fixture.apartmentService.createApartment(
                buildingId, "Owner 1", "10", 2, new BigDecimal("80.50"), 2, false);
        // Area 50.00 -> 100.00; 0 pets -> 0.00
        Long apt2 = fixture.apartmentService.createApartment(
                buildingId, "Owner 2", "11", 3, new BigDecimal("50.00"), 0, false);

        LocalDate billingInputDate = LocalDate.of(2026, 12, 18); // normalizes to 2026-12-01
        // Exactly 7 years old on 2026-12-01 -> NOT charged (must be > 7)
        fixture.residentService.createResident(apt1, "Kid", "Seven", "Test", LocalDate.of(2019, 12, 1), true);
        // 8 years old on 2026-12-01, uses elevator -> CHARGED (+10.00)
        fixture.residentService.createResident(apt1, "Kid", "Eight", "Test", LocalDate.of(2018, 11, 1), true);
        // 30 years old, does NOT use elevator -> NOT charged
        fixture.residentService.createResident(apt1, "Adult", "NoLift", "Test", LocalDate.of(1996, 5, 5), false);
        // 40 years old, uses elevator -> CHARGED (+10.00)
        fixture.residentService.createResident(apt1, "Adult", "Lift", "Test", LocalDate.of(1986, 5, 5), true);

        // Expected apt1 fee = 80.50*2.00 (161.00) + 2*10.00 (20.00) + 2*5.00 (10.00) = 191.00
        BigDecimal previewFee = fixture.monthlyPaymentService.calculateMonthlyFee(apt1, billingInputDate);
        assertEquals(new BigDecimal("191.00"), previewFee);

        MonthlyFeeBreakdownDto breakdown = fixture.monthlyPaymentService.calculateMonthlyFeeBreakdown(
                apt1, billingInputDate);
        assertEquals(new BigDecimal("161.00"), breakdown.getAreaFee());
        assertEquals(2L, breakdown.getEligibleResidentCount());
        assertEquals(new BigDecimal("20.00"), breakdown.getResidentsFee());
        assertEquals(2, breakdown.getPetCount());
        assertEquals(new BigDecimal("10.00"), breakdown.getPetsFee());
        assertEquals(new BigDecimal("191.00"), breakdown.getTotalAmount());

        Long payment1Id = fixture.monthlyPaymentService.createMonthlyPayment(apt1, billingInputDate);
        MonthlyPaymentDto payment1 = fixture.monthlyPaymentService.getMonthlyPayment(payment1Id);
        assertEquals(LocalDate.of(2026, 12, 1), payment1.getChargeMonth());
        assertEquals(new BigDecimal("191.00"), payment1.getTotalAmount());
        assertFalse(payment1.isPaid());
        assertNull(payment1.getEmployeeId());
        assertNull(payment1.getPaymentDate());
        assertNull(payment1.getPaymentMethod());

        // Duplicate charge for same apartment and month (different day in month) is rejected.
        assertThrows(IllegalStateException.class,
                () -> fixture.monthlyPaymentService.createMonthlyPayment(apt1, LocalDate.of(2026, 12, 5)));

        // Building-wide generation skips apt1 (already exists) and creates apt2 (100.00).
        List<MonthlyPaymentDto> generated = fixture.monthlyPaymentService.generateMonthlyFeesForBuilding(
                buildingId, LocalDate.of(2026, 12, 20));
        assertEquals(1, generated.size());
        assertEquals(apt2, generated.get(0).getApartmentId());
        assertEquals(new BigDecimal("100.00"), generated.get(0).getTotalAmount());

        // Employee from another company cannot register payment.
        assertThrows(IllegalStateException.class, () -> fixture.monthlyPaymentService.registerPayment(
                payment1Id, empB, LocalDate.of(2026, 12, 10), PaymentMethod.CARD));

        // Valid payment registration commits and appends to CSV.
        fixture.monthlyPaymentService.registerPayment(
                payment1Id, empA, LocalDate.of(2026, 12, 10), PaymentMethod.BANK_TRANSFER);

        MonthlyPaymentDto paidDto = fixture.monthlyPaymentService.getMonthlyPayment(payment1Id);
        assertTrue(paidDto.isPaid());
        assertEquals(empA, paidDto.getEmployeeId());
        assertEquals(LocalDate.of(2026, 12, 10), paidDto.getPaymentDate());
        assertEquals(PaymentMethod.BANK_TRANSFER, paidDto.getPaymentMethod());

        // Double payment, updating paid payment, and deleting paid payment are all rejected.
        assertThrows(IllegalStateException.class, () -> fixture.monthlyPaymentService.registerPayment(
                payment1Id, empA, LocalDate.of(2026, 12, 11), PaymentMethod.CASH));
        assertThrows(IllegalStateException.class, () -> fixture.monthlyPaymentService.updateMonthlyPayment(
                payment1Id, LocalDate.of(2026, 12, 1), new BigDecimal("200.00")));
        assertThrows(IllegalStateException.class, () -> fixture.monthlyPaymentService.deleteMonthlyPayment(payment1Id));

        // CSV contains header + 1 completed payment row (unpaid apt2 is NOT exported).
        List<String> csvLines = Files.readAllLines(csvPath);
        assertEquals(2, csvLines.size());
        assertEquals("Company,Employee,Building,Apartment,Amount Paid,Payment Date", csvLines.get(0));
        assertEquals("Alpha,Ivan Petrov,15 Central Ave,10,191.00,2026-12-10", csvLines.get(1));

        // Company sorting & filtering by revenue (Req 8a).
        List<CompanyDto> sortedCompanies = fixture.companyService.getCompaniesSortedByRevenue();
        assertEquals(List.of(compA, compB), sortedCompanies.stream().map(CompanyDto::getId).toList());
        assertEquals(new BigDecimal("191.00"), sortedCompanies.get(0).getCollectedRevenue());
        assertEquals(new BigDecimal("0.00"), sortedCompanies.get(1).getCollectedRevenue());

        List<CompanyDto> highRev = fixture.companyService.getCompaniesByMinRevenue(new BigDecimal("100.00"));
        assertEquals(List.of(compA), highRev.stream().map(CompanyDto::getId).toList());

        assertEquals(fixture.sessionsOpened.get(), fixture.sessionsClosed.get());
    }

    @Test
    void csvExportFailureAfterCommitThrowsPaymentExportExceptionWithoutRollingBackDb(@TempDir Path tempDir) {
        // Pointing export path to a directory triggers IOException when appending CSV.
        InMemoryTestFixture fixture = new InMemoryTestFixture(tempDir);

        Long compId = fixture.companyService.createCompany("Alpha", "1 St", "+3591", "a@a.bg");
        Long empId = fixture.employeeService.createEmployee(
                compId, "Ivan", "Petrov", LocalDate.of(1990, 1, 1), "+3592", "i@a.bg");
        Long buildingId = fixture.buildingService.createBuilding(
                compId, "B1", 3, new BigDecimal("10.00"),
                new BigDecimal("1.00"), new BigDecimal("5.00"), new BigDecimal("2.00"));
        Long aptId = fixture.apartmentService.createApartment(
                buildingId, "Owner", "1", 1, new BigDecimal("50.00"), 0, false);
        Long paymentId = fixture.monthlyPaymentService.createMonthlyPayment(aptId, LocalDate.of(2026, 12, 1));

        PaymentExportException ex = assertThrows(PaymentExportException.class,
                () -> fixture.monthlyPaymentService.registerPayment(
                        paymentId, empId, LocalDate.of(2026, 12, 10), PaymentMethod.CASH));
        assertNotNull(ex.getCause());

        // DB state remains committed as paid!
        MonthlyPaymentDto persisted = fixture.monthlyPaymentService.getMonthlyPayment(paymentId);
        assertTrue(persisted.isPaid());
        assertEquals(empId, persisted.getEmployeeId());
        assertEquals(PaymentMethod.CASH, persisted.getPaymentMethod());
        assertEquals(fixture.sessionsOpened.get(), fixture.sessionsClosed.get());
    }

    @Test
    void reportServiceCoversRequirements9aThrough9eIncludingReassignedEmployeeAttribution(@TempDir Path tempDir) {
        InMemoryTestFixture fixture = new InMemoryTestFixture(tempDir.resolve("paid_fees.csv"));

        Long compId = fixture.companyService.createCompany("Alpha", "1 St", "+3591", "a@a.bg");
        Long emp1 = fixture.employeeService.createEmployee(
                compId, "Ivan", "Petrov", LocalDate.of(1990, 1, 1), "+3592", "ivan@a.bg");
        Long emp2 = fixture.employeeService.createEmployee(
                compId, "Maria", "Ivanova", LocalDate.of(1992, 2, 2), "+3593", "maria@a.bg");

        Long b1 = fixture.buildingService.createBuilding(
                compId, "Building 1", 4, new BigDecimal("20.00"),
                new BigDecimal("1.00"), new BigDecimal("10.00"), new BigDecimal("5.00"));
        Long apt1 = fixture.apartmentService.createApartment(
                b1, "Owner 1", "1", 1, new BigDecimal("60.00"), 0, false);
        Long apt2 = fixture.apartmentService.createApartment(
                b1, "Owner 2", "2", 2, new BigDecimal("40.00"), 0, false);
        fixture.residentService.createResident(apt1, "Nikolay", "Georgiev", "Kolev", LocalDate.of(1985, 3, 3), true);

        Long p1 = fixture.monthlyPaymentService.createMonthlyPayment(apt1, LocalDate.of(2026, 11, 1)); // 70.00
        Long p2 = fixture.monthlyPaymentService.createMonthlyPayment(apt2, LocalDate.of(2026, 11, 1)); // 40.00

        // emp1 collects p1 (70.00); p2 (40.00) remains unpaid.
        fixture.monthlyPaymentService.registerPayment(p1, emp1, LocalDate.of(2026, 11, 10), PaymentMethod.CARD);

        // Reassign building b1 from emp1 to emp2.
        fixture.buildingService.assignEmployeeToBuilding(b1, emp2);

        // 9a: Serviced buildings per employee in company
        List<EmployeeBuildingsReportDto> servicedReport = fixture.reportService.getServicedBuildingsByCompany(compId);
        assertEquals(2, servicedReport.size());
        EmployeeBuildingsReportDto emp2Row = servicedReport.stream()
                .filter(r -> r.getEmployeeId().equals(emp2)).findFirst().orElseThrow();
        EmployeeBuildingsReportDto emp1Row = servicedReport.stream()
                .filter(r -> r.getEmployeeId().equals(emp1)).findFirst().orElseThrow();
        assertEquals(1, emp2Row.getBuildingCount());
        assertEquals(0, emp1Row.getBuildingCount());

        // 9b: Apartments in building
        BuildingApartmentsReportDto aptReport = fixture.reportService.getApartmentsReportByBuilding(b1);
        assertEquals(2, aptReport.getApartmentCount());
        assertEquals(2, aptReport.getApartments().size());

        // 9c: Residents in building
        BuildingResidentsReportDto resReport = fixture.reportService.getResidentsReportByBuilding(b1);
        assertEquals(1, resReport.getResidentCount());
        assertEquals(1, resReport.getResidents().size());

        // 9d: Due (unpaid) amounts -> company (40.00), building (40.00), emp2 (40.00), emp1 (0.00)
        PaymentSummaryReportDto dueCompany = fixture.reportService.getDuePaymentsReportByCompany(compId);
        assertEquals(1, dueCompany.getPaymentCount());
        assertEquals(new BigDecimal("40.00"), dueCompany.getTotalAmount());
        assertEquals(p2, dueCompany.getPayments().get(0).getId());

        PaymentSummaryReportDto dueBuilding = fixture.reportService.getDuePaymentsReportByBuilding(b1);
        assertEquals(new BigDecimal("40.00"), dueBuilding.getTotalAmount());

        PaymentSummaryReportDto dueEmp2 = fixture.reportService.getDuePaymentsReportByEmployee(emp2);
        assertEquals(new BigDecimal("40.00"), dueEmp2.getTotalAmount());
        PaymentSummaryReportDto dueEmp1 = fixture.reportService.getDuePaymentsReportByEmployee(emp1);
        assertEquals(new BigDecimal("0.00"), dueEmp1.getTotalAmount());

        // 9e: Paid amounts -> company (70.00), building (70.00), emp1 (70.00 - collected by emp1!), emp2 (0.00)
        PaymentSummaryReportDto paidCompany = fixture.reportService.getPaidPaymentsReportByCompany(compId);
        assertEquals(1, paidCompany.getPaymentCount());
        assertEquals(new BigDecimal("70.00"), paidCompany.getTotalAmount());

        PaymentSummaryReportDto paidBuilding = fixture.reportService.getPaidPaymentsReportByBuilding(b1);
        assertEquals(new BigDecimal("70.00"), paidBuilding.getTotalAmount());

        PaymentSummaryReportDto paidEmp1 = fixture.reportService.getPaidPaymentsReportByEmployee(emp1);
        assertEquals(new BigDecimal("70.00"), paidEmp1.getTotalAmount());
        PaymentSummaryReportDto paidEmp2 = fixture.reportService.getPaidPaymentsReportByEmployee(emp2);
        assertEquals(new BigDecimal("0.00"), paidEmp2.getTotalAmount());

        // All-entities summary variants work
        assertEquals(1, fixture.reportService.getDuePaymentsReportForAllCompanies().size());
        assertEquals(1, fixture.reportService.getPaidPaymentsReportForAllBuildings().size());
        assertEquals(2, fixture.reportService.getPaidPaymentsReportForAllEmployees().size());

        // Confirm BuildingDto has a readable toString()
        BuildingDto bDto = fixture.buildingService.getBuilding(b1);
        assertTrue(bDto.toString().contains("Building 1"));

        assertEquals(fixture.sessionsOpened.get(), fixture.sessionsClosed.get());
    }

    @Test
    void sampleDataSeederPopulatesPresentationScenarioAndSkipsDuplicateRuns(@TempDir Path tempDir) throws IOException {
        Path csvPath = tempDir.resolve("paid_fees.csv");
        InMemoryTestFixture fixture = new InMemoryTestFixture(csvPath);
        SampleDataSeeder seeder = new SampleDataSeeder(
                fixture.companyService,
                fixture.employeeService,
                fixture.buildingService,
                fixture.apartmentService,
                fixture.residentService,
                fixture.monthlyPaymentService);

        seeder.seedDemoData();
        // Calling a second time should safely skip without duplicating records.
        seeder.seedDemoData();

        assertEquals(2, fixture.companyService.getAllCompanies().size());
        assertEquals(3, fixture.employeeService.getAllEmployees().size());
        assertEquals(3, fixture.buildingService.getAllBuildings().size());
        assertEquals(4, fixture.apartmentService.getAllApartments().size());
        assertEquals(7, fixture.residentService.getAllResidents().size());
        assertEquals(2, fixture.monthlyPaymentService.getPaidMonthlyPayments().size());
        assertEquals(2, fixture.monthlyPaymentService.getUnpaidMonthlyPayments().size());

        List<String> csvLines = Files.readAllLines(csvPath);
        assertEquals(3, csvLines.size()); // header + 2 paid fees
        assertEquals(fixture.sessionsOpened.get(), fixture.sessionsClosed.get());
    }
}
