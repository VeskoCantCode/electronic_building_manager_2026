package org.informatics.demo;

import org.informatics.data.PaymentMethod;
import org.informatics.dto.BuildingDto;
import org.informatics.dto.MonthlyPaymentDto;
import org.informatics.service.ApartmentService;
import org.informatics.service.BuildingService;
import org.informatics.service.CompanyService;
import org.informatics.service.EmployeeService;
import org.informatics.service.MonthlyPaymentService;
import org.informatics.service.ResidentService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Loads a realistic, self-contained presentation dataset through the Service layer so
 * all core workflows (auto-assignment, fee calculation, CSV export, sorting, and reports)
 * can be demonstrated immediately.
 */
public class SampleDataSeeder {
    private static final String DEMO_COMPANY_PRIMARY = "HomeCare Ltd";
    private static final String DEMO_COMPANY_SECONDARY = "Urban Estates Ltd";

    private final CompanyService companyService;
    private final EmployeeService employeeService;
    private final BuildingService buildingService;
    private final ApartmentService apartmentService;
    private final ResidentService residentService;
    private final MonthlyPaymentService monthlyPaymentService;

    public SampleDataSeeder(
            CompanyService companyService,
            EmployeeService employeeService,
            BuildingService buildingService,
            ApartmentService apartmentService,
            ResidentService residentService,
            MonthlyPaymentService monthlyPaymentService) {
        this.companyService = companyService;
        this.employeeService = employeeService;
        this.buildingService = buildingService;
        this.apartmentService = apartmentService;
        this.residentService = residentService;
        this.monthlyPaymentService = monthlyPaymentService;
    }

    public void seedDemoData() {
        boolean alreadySeeded = companyService.getAllCompanies().stream()
                .anyMatch(c -> DEMO_COMPANY_PRIMARY.equalsIgnoreCase(c.getName()));
        if (alreadySeeded) {
            System.out.println("Demo data ('" + DEMO_COMPANY_PRIMARY
                    + "') is already loaded in the database. Skipping duplicate seed.");
            return;
        }

        LocalDate today = LocalDate.now();
        LocalDate billingMonth = today.withDayOfMonth(1);

        // 1. Companies
        Long homeCareId = companyService.createCompany(
                DEMO_COMPANY_PRIMARY, "10 Vitosha Blvd, Sofia", "+359888100100", "office@homecare.bg");
        Long urbanEstatesId = companyService.createCompany(
                DEMO_COMPANY_SECONDARY, "25 Tsarigradsko Shose, Sofia", "+359888200200", "contact@urbanestates.bg");

        // 2. Employees
        Long ivanId = employeeService.createEmployee(
                homeCareId, "Ivan", "Petrov", today.minusYears(34), "+359888101001", "ivan@homecare.bg");
        Long mariaId = employeeService.createEmployee(
                homeCareId, "Maria", "Ivanova", today.minusYears(29), "+359888101002", "maria@homecare.bg");
        Long georgiId = employeeService.createEmployee(
                urbanEstatesId, "Georgi", "Kolev", today.minusYears(41), "+359888202001", "georgi@urbanestates.bg");

        // 3. Buildings (auto-assigned to the active employee with fewest buildings in each company)
        Long building1Id = buildingService.createBuilding(
                homeCareId, "15 Graf Ignatiev St", 5,
                new BigDecimal("120.00"), new BigDecimal("2.00"), new BigDecimal("10.00"), new BigDecimal("5.00"));
        Long building2Id = buildingService.createBuilding(
                homeCareId, "42 Rakovski St", 4,
                new BigDecimal("85.00"), new BigDecimal("1.50"), new BigDecimal("8.00"), new BigDecimal("4.00"));
        Long building3Id = buildingService.createBuilding(
                urbanEstatesId, "8 Bulgaria Blvd", 6,
                new BigDecimal("150.00"), new BigDecimal("2.50"), new BigDecimal("12.00"), new BigDecimal("6.00"));

        // 4. Apartments
        Long apt1A = apartmentService.createApartment(
                building1Id, "Dimitar Stoyanov", "1A", 2, new BigDecimal("80.00"), 1, false);
        Long apt1B = apartmentService.createApartment(
                building1Id, "Elena Nikolova", "2B", 4, new BigDecimal("65.00"), 0, false);
        Long apt2A = apartmentService.createApartment(
                building2Id, "Petar Georgiev", "1", 1, new BigDecimal("70.00"), 2, false);
        Long apt3A = apartmentService.createApartment(
                building3Id, "Svetlana Dimitrova", "5A", 5, new BigDecimal("95.00"), 1, false);

        // 5. Residents (demonstrates age > 7 + elevator rule)
        // Apt 1A: 1 adult using elevator (charged), 1 child aged 6 using elevator (NOT charged), 1 adult no elevator (NOT charged)
        residentService.createResident(apt1A, "Dimitar", "Ivanov", "Stoyanov", today.minusYears(38), true);
        residentService.createResident(apt1A, "Kaloyan", "Dimitrov", "Stoyanov", today.minusYears(6), true);
        residentService.createResident(apt1A, "Petya", "Georgieva", "Stoyanova", today.minusYears(35), false);

        // Apt 1B: 2 residents > 7 using elevator (both charged)
        residentService.createResident(apt1B, "Elena", "Todorova", "Nikolova", today.minusYears(42), true);
        residentService.createResident(apt1B, "Viktor", "Nikolov", "Nikolov", today.minusYears(10), true);

        // Apt 2A: 1 resident > 7 using elevator
        residentService.createResident(apt2A, "Petar", "Hristov", "Georgiev", today.minusYears(51), true);

        // Apt 3A: 1 resident > 7 using elevator
        residentService.createResident(apt3A, "Svetlana", "Petrova", "Dimitrova", today.minusYears(33), true);

        // 6. Generate monthly fees for all three buildings
        List<MonthlyPaymentDto> b1Fees = monthlyPaymentService.generateMonthlyFeesForBuilding(building1Id, billingMonth);
        List<MonthlyPaymentDto> b2Fees = monthlyPaymentService.generateMonthlyFeesForBuilding(building2Id, billingMonth);
        List<MonthlyPaymentDto> b3Fees = monthlyPaymentService.generateMonthlyFeesForBuilding(building3Id, billingMonth);

        // 7. Register payments for 2 fees (writes to paid_fees.csv), leaving the other 2 unpaid for due reports
        MonthlyPaymentDto apt1AFee = b1Fees.stream()
                .filter(p -> p.getApartmentId().equals(apt1A)).findFirst().orElseThrow();
        monthlyPaymentService.registerPayment(apt1AFee.getId(), ivanId, today, PaymentMethod.BANK_TRANSFER);

        MonthlyPaymentDto apt3AFee = b3Fees.get(0);
        monthlyPaymentService.registerPayment(apt3AFee.getId(), georgiId, today, PaymentMethod.CARD);

        // Print clear presentation summary
        BuildingDto b1 = buildingService.getBuilding(building1Id);
        BuildingDto b2 = buildingService.getBuilding(building2Id);
        BuildingDto b3 = buildingService.getBuilding(building3Id);

        System.out.println();
        System.out.println("Demo dataset loaded successfully!");
        System.out.println("  Companies:");
        System.out.printf("    [%d] %s%n", homeCareId, DEMO_COMPANY_PRIMARY);
        System.out.printf("    [%d] %s%n", urbanEstatesId, DEMO_COMPANY_SECONDARY);
        System.out.println("  Employees:");
        System.out.printf("    [%d] Ivan Petrov (%s)%n", ivanId, DEMO_COMPANY_PRIMARY);
        System.out.printf("    [%d] Maria Ivanova (%s)%n", mariaId, DEMO_COMPANY_PRIMARY);
        System.out.printf("    [%d] Georgi Kolev (%s)%n", georgiId, DEMO_COMPANY_SECONDARY);
        System.out.println("  Buildings (auto-assigned):");
        System.out.printf("    [%d] %s -> %s %s%n", b1.getId(), b1.getAddress(), b1.getEmployeeFirstName(), b1.getEmployeeLastName());
        System.out.printf("    [%d] %s -> %s %s%n", b2.getId(), b2.getAddress(), b2.getEmployeeFirstName(), b2.getEmployeeLastName());
        System.out.printf("    [%d] %s -> %s %s%n", b3.getId(), b3.getAddress(), b3.getEmployeeFirstName(), b3.getEmployeeLastName());
        System.out.println("  Monthly fees generated for " + billingMonth + ":");
        System.out.printf("    Paid (exported to paid_fees.csv): Apt 1A (%s), Apt 5A (%s)%n",
                apt1AFee.getTotalAmount(), apt3AFee.getTotalAmount());
        System.out.printf("    Unpaid (for due reports): %d fee(s) remaining (Building 1 Apt 2B, Building 2 Apt 1)%n",
                (b1Fees.size() - 1) + b2Fees.size());
    }
}
