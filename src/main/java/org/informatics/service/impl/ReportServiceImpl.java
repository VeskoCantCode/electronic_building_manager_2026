package org.informatics.service.impl;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.informatics.dao.BuildingDao;
import org.informatics.dao.CompanyDao;
import org.informatics.dao.EmployeeDao;
import org.informatics.data.Apartment;
import org.informatics.data.Building;
import org.informatics.data.Company;
import org.informatics.data.Employee;
import org.informatics.data.MonthlyPayment;
import org.informatics.data.Resident;
import org.informatics.dto.ApartmentDto;
import org.informatics.dto.BuildingApartmentsReportDto;
import org.informatics.dto.BuildingDto;
import org.informatics.dto.BuildingResidentsReportDto;
import org.informatics.dto.EmployeeBuildingsReportDto;
import org.informatics.dto.MonthlyPaymentDto;
import org.informatics.dto.PaymentSummaryReportDto;
import org.informatics.dto.ResidentDto;
import org.informatics.service.ReportService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class ReportServiceImpl implements ReportService {
    private static final Comparator<EmployeeBuildingsReportDto> EMPLOYEE_REPORT_ORDER = Comparator
            .comparing(EmployeeBuildingsReportDto::getEmployeeLastName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(EmployeeBuildingsReportDto::getEmployeeFirstName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(EmployeeBuildingsReportDto::getEmployeeId);

    private static final Comparator<BuildingDto> BUILDING_ORDER = Comparator
            .comparing(BuildingDto::getAddress, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(BuildingDto::getId);

    private static final Comparator<ApartmentDto> APARTMENT_ORDER = Comparator
            .comparing(ApartmentDto::getFloor)
            .thenComparing(ApartmentDto::getApartmentNumber, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(ApartmentDto::getId);

    private static final Comparator<ResidentDto> RESIDENT_ORDER = Comparator
            .comparing(ResidentDto::getLastName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(ResidentDto::getFirstName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(ResidentDto::getMiddleName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(ResidentDto::getId);

    private static final Comparator<MonthlyPaymentDto> PAYMENT_ORDER = Comparator
            .comparing(MonthlyPaymentDto::getChargeMonth)
            .thenComparing(MonthlyPaymentDto::getId);

    private static final Comparator<PaymentSummaryReportDto> SUMMARY_ORDER = Comparator
            .comparing(PaymentSummaryReportDto::getEntityName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(PaymentSummaryReportDto::getEntityId);

    private final CompanyDao companyDao;
    private final EmployeeDao employeeDao;
    private final BuildingDao buildingDao;
    private final SessionFactory sessionFactory;

    public ReportServiceImpl(
            CompanyDao companyDao,
            EmployeeDao employeeDao,
            BuildingDao buildingDao,
            SessionFactory sessionFactory) {
        this.companyDao = companyDao;
        this.employeeDao = employeeDao;
        this.buildingDao = buildingDao;
        this.sessionFactory = sessionFactory;
    }

    @Override
    public List<EmployeeBuildingsReportDto> getServicedBuildingsByCompany(Long companyId) {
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

            List<EmployeeBuildingsReportDto> result = new ArrayList<>();
            for (Employee employee : employees) {
                List<BuildingDto> buildings = new ArrayList<>();
                if (employee.getBuildings() != null) {
                    for (Building building : employee.getBuildings()) {
                        buildings.add(toBuildingDto(building));
                    }
                }
                buildings.sort(BUILDING_ORDER);
                result.add(new EmployeeBuildingsReportDto(
                        employee.getId(),
                        employee.getFirstName(),
                        employee.getLastName(),
                        company.getId(),
                        company.getName(),
                        buildings.size(),
                        List.copyOf(buildings)));
            }
            result.sort(EMPLOYEE_REPORT_ORDER);
            return result;
        }
    }

    @Override
    public BuildingApartmentsReportDto getApartmentsReportByBuilding(Long buildingId) {
        requireId(buildingId, "Building id");
        try (Session session = sessionFactory.openSession()) {
            Building building = buildingDao.readById(session, buildingId);
            if (building == null) {
                throw new IllegalArgumentException("Building not found.");
            }

            List<ApartmentDto> apartments = new ArrayList<>();
            if (building.getApartments() != null) {
                for (Apartment apartment : building.getApartments()) {
                    apartments.add(toApartmentDto(apartment));
                }
            }
            apartments.sort(APARTMENT_ORDER);

            return new BuildingApartmentsReportDto(
                    building.getId(),
                    building.getAddress(),
                    apartments.size(),
                    List.copyOf(apartments));
        }
    }

    @Override
    public BuildingResidentsReportDto getResidentsReportByBuilding(Long buildingId) {
        requireId(buildingId, "Building id");
        try (Session session = sessionFactory.openSession()) {
            Building building = buildingDao.readById(session, buildingId);
            if (building == null) {
                throw new IllegalArgumentException("Building not found.");
            }

            List<ResidentDto> residents = new ArrayList<>();
            if (building.getApartments() != null) {
                for (Apartment apartment : building.getApartments()) {
                    if (apartment.getResidents() != null) {
                        for (Resident resident : apartment.getResidents()) {
                            residents.add(toResidentDto(resident));
                        }
                    }
                }
            }
            residents.sort(RESIDENT_ORDER);

            return new BuildingResidentsReportDto(
                    building.getId(),
                    building.getAddress(),
                    residents.size(),
                    List.copyOf(residents));
        }
    }

    @Override
    public PaymentSummaryReportDto getDuePaymentsReportByCompany(Long companyId) {
        return loadCompanyPaymentsReport(companyId, false);
    }

    @Override
    public List<PaymentSummaryReportDto> getDuePaymentsReportForAllCompanies() {
        return loadAllCompaniesPaymentsReport(false);
    }

    @Override
    public PaymentSummaryReportDto getDuePaymentsReportByBuilding(Long buildingId) {
        return loadBuildingPaymentsReport(buildingId, false);
    }

    @Override
    public List<PaymentSummaryReportDto> getDuePaymentsReportForAllBuildings() {
        return loadAllBuildingsPaymentsReport(false);
    }

    @Override
    public PaymentSummaryReportDto getDuePaymentsReportByEmployee(Long employeeId) {
        return loadEmployeePaymentsReport(employeeId, false);
    }

    @Override
    public List<PaymentSummaryReportDto> getDuePaymentsReportForAllEmployees() {
        return loadAllEmployeesPaymentsReport(false);
    }

    @Override
    public PaymentSummaryReportDto getPaidPaymentsReportByCompany(Long companyId) {
        return loadCompanyPaymentsReport(companyId, true);
    }

    @Override
    public List<PaymentSummaryReportDto> getPaidPaymentsReportForAllCompanies() {
        return loadAllCompaniesPaymentsReport(true);
    }

    @Override
    public PaymentSummaryReportDto getPaidPaymentsReportByBuilding(Long buildingId) {
        return loadBuildingPaymentsReport(buildingId, true);
    }

    @Override
    public List<PaymentSummaryReportDto> getPaidPaymentsReportForAllBuildings() {
        return loadAllBuildingsPaymentsReport(true);
    }

    @Override
    public PaymentSummaryReportDto getPaidPaymentsReportByEmployee(Long employeeId) {
        return loadEmployeePaymentsReport(employeeId, true);
    }

    @Override
    public List<PaymentSummaryReportDto> getPaidPaymentsReportForAllEmployees() {
        return loadAllEmployeesPaymentsReport(true);
    }

    private PaymentSummaryReportDto loadCompanyPaymentsReport(Long companyId, boolean paid) {
        requireId(companyId, "Company id");
        try (Session session = sessionFactory.openSession()) {
            Company company = companyDao.readById(session, companyId);
            if (company == null) {
                throw new IllegalArgumentException("Company not found.");
            }
            return buildCompanyPaymentSummary(company, paid);
        }
    }

    private List<PaymentSummaryReportDto> loadAllCompaniesPaymentsReport(boolean paid) {
        try (Session session = sessionFactory.openSession()) {
            return companyDao.readAll(session).stream()
                    .map(company -> buildCompanyPaymentSummary(company, paid))
                    .sorted(SUMMARY_ORDER)
                    .toList();
        }
    }

    private PaymentSummaryReportDto loadBuildingPaymentsReport(Long buildingId, boolean paid) {
        requireId(buildingId, "Building id");
        try (Session session = sessionFactory.openSession()) {
            Building building = buildingDao.readById(session, buildingId);
            if (building == null) {
                throw new IllegalArgumentException("Building not found.");
            }
            return buildBuildingPaymentSummary(building, paid);
        }
    }

    private List<PaymentSummaryReportDto> loadAllBuildingsPaymentsReport(boolean paid) {
        try (Session session = sessionFactory.openSession()) {
            return buildingDao.readAll(session).stream()
                    .map(building -> buildBuildingPaymentSummary(building, paid))
                    .sorted(SUMMARY_ORDER)
                    .toList();
        }
    }

    private PaymentSummaryReportDto loadEmployeePaymentsReport(Long employeeId, boolean paid) {
        requireId(employeeId, "Employee id");
        try (Session session = sessionFactory.openSession()) {
            Employee employee = employeeDao.readById(session, employeeId);
            if (employee == null) {
                throw new IllegalArgumentException("Employee not found.");
            }
            return buildEmployeePaymentSummary(employee, paid);
        }
    }

    private List<PaymentSummaryReportDto> loadAllEmployeesPaymentsReport(boolean paid) {
        try (Session session = sessionFactory.openSession()) {
            return employeeDao.readAll(session).stream()
                    .map(employee -> buildEmployeePaymentSummary(employee, paid))
                    .sorted(SUMMARY_ORDER)
                    .toList();
        }
    }

    private PaymentSummaryReportDto buildCompanyPaymentSummary(Company company, boolean paid) {
        List<MonthlyPaymentDto> matchingPayments = new ArrayList<>();
        collectPaymentsFromBuildings(company.getBuildings(), paid, matchingPayments);
        return buildPaymentSummary(company.getId(), company.getName(), matchingPayments);
    }

    private PaymentSummaryReportDto buildBuildingPaymentSummary(Building building, boolean paid) {
        List<MonthlyPaymentDto> matchingPayments = new ArrayList<>();
        collectPaymentsFromBuilding(building, paid, matchingPayments);
        return buildPaymentSummary(building.getId(), building.getAddress(), matchingPayments);
    }

    private PaymentSummaryReportDto buildEmployeePaymentSummary(Employee employee, boolean paid) {
        List<MonthlyPaymentDto> matchingPayments = new ArrayList<>();
        if (paid) {
            // Paid sums reflect payments recorded as collected by this employee.
            Set<MonthlyPayment> recordedPayments = employee.getMonthly_payments();
            if (recordedPayments != null) {
                for (MonthlyPayment payment : recordedPayments) {
                    if (isPaid(payment)) {
                        matchingPayments.add(toMonthlyPaymentDto(payment));
                    }
                }
            }
        } else {
            // Due sums reflect unpaid fees on buildings currently serviced by this employee.
            collectPaymentsFromBuildings(employee.getBuildings(), false, matchingPayments);
        }

        String employeeName = employee.getFirstName() + " " + employee.getLastName();
        return buildPaymentSummary(employee.getId(), employeeName, matchingPayments);
    }

    private void collectPaymentsFromBuildings(
            Set<Building> buildings,
            boolean paid,
            List<MonthlyPaymentDto> target) {
        if (buildings == null) {
            return;
        }
        for (Building building : buildings) {
            collectPaymentsFromBuilding(building, paid, target);
        }
    }

    private void collectPaymentsFromBuilding(
            Building building,
            boolean paid,
            List<MonthlyPaymentDto> target) {
        if (building == null || building.getApartments() == null) {
            return;
        }
        for (Apartment apartment : building.getApartments()) {
            if (apartment.getMonthlyPayments() == null) {
                continue;
            }
            for (MonthlyPayment payment : apartment.getMonthlyPayments()) {
                if (isPaid(payment) == paid) {
                    target.add(toMonthlyPaymentDto(payment));
                }
            }
        }
    }

    private PaymentSummaryReportDto buildPaymentSummary(
            Long entityId,
            String entityName,
            List<MonthlyPaymentDto> payments) {
        payments.sort(PAYMENT_ORDER);
        BigDecimal totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        for (MonthlyPaymentDto payment : payments) {
            if (payment.getTotalAmount() != null) {
                totalAmount = totalAmount.add(payment.getTotalAmount());
            }
        }
        return new PaymentSummaryReportDto(
                entityId,
                entityName,
                payments.size(),
                totalAmount.setScale(2, RoundingMode.HALF_UP),
                List.copyOf(payments));
    }

    private boolean isPaid(MonthlyPayment payment) {
        return payment.getPaymentDate() != null
                || payment.getPaymentMethod() != null
                || payment.getEmployee() != null;
    }

    private BuildingDto toBuildingDto(Building building) {
        Company company = building.getCompany();
        Employee employee = building.getEmployee();
        int apartmentCount = 0;
        BigDecimal totalApartmentArea = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        if (building.getApartments() != null) {
            for (Apartment apartment : building.getApartments()) {
                apartmentCount++;
                if (apartment.getArea() != null) {
                    totalApartmentArea = totalApartmentArea.add(apartment.getArea());
                }
            }
        }
        return new BuildingDto(
                building.getId(),
                company.getId(),
                company.getName(),
                employee.getId(),
                employee.getFirstName(),
                employee.getLastName(),
                building.getAddress(),
                building.getFloors(),
                building.getCommonArea(),
                building.getPricePerSquareMeter(),
                building.getResidentFee(),
                building.getPetFee(),
                building.getIsActive(),
                apartmentCount,
                totalApartmentArea);
    }

    private ApartmentDto toApartmentDto(Apartment apartment) {
        Building building = apartment.getBuilding();
        int residentCount = apartment.getResidents() == null ? 0 : apartment.getResidents().size();
        return new ApartmentDto(
                apartment.getId(),
                building.getId(),
                building.getAddress(),
                apartment.getOwnerName(),
                apartment.getApartmentNumber(),
                apartment.getFloor(),
                apartment.getArea(),
                apartment.getPetCount(),
                apartment.getIsAvailable(),
                residentCount);
    }

    private ResidentDto toResidentDto(Resident resident) {
        Apartment apartment = resident.getApartment();
        Building building = apartment.getBuilding();
        int age = Period.between(resident.getBirthDate(), LocalDate.now()).getYears();
        return new ResidentDto(
                resident.getId(),
                apartment.getId(),
                apartment.getApartmentNumber(),
                building.getId(),
                building.getAddress(),
                resident.getFirstName(),
                resident.getMiddleName(),
                resident.getLastName(),
                resident.getBirthDate(),
                age,
                resident.getUsesElevator());
    }

    private MonthlyPaymentDto toMonthlyPaymentDto(MonthlyPayment payment) {
        Apartment apartment = payment.getApartment();
        Building building = apartment.getBuilding();
        Company company = building.getCompany();
        Employee employee = payment.getEmployee();

        Long employeeId = employee == null ? null : employee.getId();
        String employeeFirstName = employee == null ? null : employee.getFirstName();
        String employeeLastName = employee == null ? null : employee.getLastName();

        return new MonthlyPaymentDto(
                payment.getId(),
                apartment.getId(),
                apartment.getApartmentNumber(),
                building.getId(),
                building.getAddress(),
                company.getId(),
                company.getName(),
                employeeId,
                employeeFirstName,
                employeeLastName,
                payment.getChargeMonth(),
                payment.getTotalAmount(),
                payment.getPaymentDate(),
                payment.getPaymentMethod(),
                isPaid(payment));
    }

    private void requireId(Long id, String fieldName) {
        if (id == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }
}
