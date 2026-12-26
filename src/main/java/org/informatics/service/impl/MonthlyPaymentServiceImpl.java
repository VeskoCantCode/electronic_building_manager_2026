package org.informatics.service.impl;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.informatics.dao.ApartmentDao;
import org.informatics.dao.BuildingDao;
import org.informatics.dao.EmployeeDao;
import org.informatics.dao.MonthlyPaymentDao;
import org.informatics.data.Apartment;
import org.informatics.data.Building;
import org.informatics.data.Company;
import org.informatics.data.Employee;
import org.informatics.data.MonthlyPayment;
import org.informatics.data.PaymentMethod;
import org.informatics.data.Resident;
import org.informatics.dto.MonthlyFeeBreakdownDto;
import org.informatics.dto.MonthlyPaymentDto;
import org.informatics.dto.PaidFeeExportDto;
import org.informatics.exception.PaymentExportException;
import org.informatics.service.MonthlyPaymentService;
import org.informatics.util.PaidFeeCsvWriter;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class MonthlyPaymentServiceImpl implements MonthlyPaymentService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999.99");
    private static final int ELEVATOR_FEE_MIN_EXCLUSIVE_AGE = 7;
    private static final Path DEFAULT_EXPORT_PATH = Path.of("paid_fees.csv");

    private final MonthlyPaymentDao monthlyPaymentDao;
    private final ApartmentDao apartmentDao;
    private final BuildingDao buildingDao;
    private final EmployeeDao employeeDao;
    private final SessionFactory sessionFactory;
    private final PaidFeeCsvWriter paidFeeCsvWriter;

    public MonthlyPaymentServiceImpl(
            MonthlyPaymentDao monthlyPaymentDao,
            ApartmentDao apartmentDao,
            BuildingDao buildingDao,
            EmployeeDao employeeDao,
            SessionFactory sessionFactory) {
        this(monthlyPaymentDao, apartmentDao, buildingDao, employeeDao, sessionFactory, DEFAULT_EXPORT_PATH);
    }

    public MonthlyPaymentServiceImpl(
            MonthlyPaymentDao monthlyPaymentDao,
            ApartmentDao apartmentDao,
            BuildingDao buildingDao,
            EmployeeDao employeeDao,
            SessionFactory sessionFactory,
            Path exportFilePath) {
        this.monthlyPaymentDao = monthlyPaymentDao;
        this.apartmentDao = apartmentDao;
        this.buildingDao = buildingDao;
        this.employeeDao = employeeDao;
        this.sessionFactory = sessionFactory;
        this.paidFeeCsvWriter = new PaidFeeCsvWriter(exportFilePath);
    }

    @Override
    public BigDecimal calculateMonthlyFee(Long apartmentId, LocalDate chargeMonth) {
        return calculateMonthlyFeeBreakdown(apartmentId, chargeMonth).getTotalAmount();
    }

    @Override
    public MonthlyFeeBreakdownDto calculateMonthlyFeeBreakdown(Long apartmentId, LocalDate chargeMonth) {
        requireId(apartmentId, "Apartment id");
        LocalDate normalizedMonth = normalizeChargeMonth(chargeMonth);

        try (Session session = sessionFactory.openSession()) {
            Apartment apartment = apartmentDao.readById(session, apartmentId);
            if (apartment == null) {
                throw new IllegalArgumentException("Apartment not found.");
            }
            return buildFeeBreakdown(apartment, normalizedMonth);
        }
    }

    // Creates an unpaid monthly fee using the automatic fee calculation formula.
    @Override
    public Long createMonthlyPayment(Long apartmentId, LocalDate chargeMonth) {
        requireId(apartmentId, "Apartment id");
        LocalDate normalizedMonth = normalizeChargeMonth(chargeMonth);

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Apartment apartment = apartmentDao.readById(session, apartmentId);
                if (apartment == null) {
                    throw new IllegalArgumentException("Apartment not found.");
                }
                ensureNoDuplicateChargeMonth(apartment, normalizedMonth, null);

                BigDecimal calculatedAmount = computeMonthlyFee(apartment, normalizedMonth);
                MonthlyPayment monthlyPayment = buildUnpaidMonthlyPayment(apartment, normalizedMonth, calculatedAmount);
                monthlyPaymentDao.create(session, monthlyPayment);

                transaction.commit();
                return monthlyPayment.getId();
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    @Override
    public List<MonthlyPaymentDto> generateMonthlyFeesForBuilding(Long buildingId, LocalDate chargeMonth) {
        requireId(buildingId, "Building id");
        LocalDate normalizedMonth = normalizeChargeMonth(chargeMonth);

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Building building = buildingDao.readById(session, buildingId);
                if (building == null) {
                    throw new IllegalArgumentException("Building not found.");
                }

                Set<Apartment> apartments = building.getApartments();
                if (apartments == null || apartments.isEmpty()) {
                    transaction.commit();
                    return List.of();
                }

                List<MonthlyPayment> createdPayments = new ArrayList<>();
                for (Apartment apartment : apartments) {
                    if (hasChargeForMonth(apartment, normalizedMonth, null)) {
                        continue;
                    }
                    BigDecimal calculatedAmount = computeMonthlyFee(apartment, normalizedMonth);
                    MonthlyPayment monthlyPayment = buildUnpaidMonthlyPayment(
                            apartment, normalizedMonth, calculatedAmount);
                    monthlyPaymentDao.create(session, monthlyPayment);
                    createdPayments.add(monthlyPayment);
                }

                session.flush();
                List<MonthlyPaymentDto> result = createdPayments.stream()
                        .map(this::toDto)
                        .toList();
                transaction.commit();
                return result;
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    @Override
    public MonthlyPaymentDto getMonthlyPayment(Long id) {
        requireId(id, "Monthly payment id");
        try (Session session = sessionFactory.openSession()) {
            MonthlyPayment monthlyPayment = monthlyPaymentDao.readById(session, id);
            if (monthlyPayment == null) {
                throw new IllegalArgumentException("Monthly payment not found.");
            }
            return toDto(monthlyPayment);
        }
    }

    @Override
    public List<MonthlyPaymentDto> getAllMonthlyPayments() {
        try (Session session = sessionFactory.openSession()) {
            return monthlyPaymentDao.readAll(session).stream()
                    .map(this::toDto)
                    .toList();
        }
    }

    @Override
    public void updateMonthlyPayment(Long id, LocalDate chargeMonth, BigDecimal totalAmount) {
        requireId(id, "Monthly payment id");
        LocalDate normalizedMonth = normalizeChargeMonth(chargeMonth);
        BigDecimal validAmount = requireAmount(totalAmount, "Total amount");

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                MonthlyPayment existingPayment = monthlyPaymentDao.readById(session, id);
                if (existingPayment == null) {
                    throw new IllegalArgumentException("Monthly payment not found.");
                }
                if (isPaid(existingPayment)) {
                    throw new IllegalStateException("Paid monthly payment cannot be updated.");
                }
                ensureNoDuplicateChargeMonth(existingPayment.getApartment(), normalizedMonth, id);

                MonthlyPayment updatedPayment = new MonthlyPayment();
                updatedPayment.setChargeMonth(normalizedMonth);
                updatedPayment.setTotalAmount(validAmount);
                updatedPayment.setPaymentDate(null);
                updatedPayment.setPaymentMethod(null);
                monthlyPaymentDao.update(session, id, updatedPayment);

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
    public void deleteMonthlyPayment(Long id) {
        requireId(id, "Monthly payment id");

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                MonthlyPayment existingPayment = monthlyPaymentDao.readById(session, id);
                if (existingPayment == null) {
                    throw new IllegalArgumentException("Monthly payment not found.");
                }
                if (isPaid(existingPayment)) {
                    throw new IllegalStateException("Paid monthly payment cannot be deleted.");
                }

                monthlyPaymentDao.delete(session, id);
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
    public void registerPayment(
            Long monthlyPaymentId,
            Long employeeId,
            LocalDate paymentDate,
            PaymentMethod paymentMethod) {
        requireId(monthlyPaymentId, "Monthly payment id");
        requireId(employeeId, "Employee id");
        LocalDate validPaymentDate = requirePaymentDate(paymentDate);
        if (paymentMethod == null) {
            throw new IllegalArgumentException("Payment method is required.");
        }

        PaidFeeExportDto exportDto;
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                MonthlyPayment monthlyPayment = monthlyPaymentDao.readById(session, monthlyPaymentId);
                if (monthlyPayment == null) {
                    throw new IllegalArgumentException("Monthly payment not found.");
                }
                if (isPaid(monthlyPayment)) {
                    throw new IllegalStateException("Monthly payment has already been paid.");
                }

                Employee employee = employeeDao.readById(session, employeeId);
                if (employee == null) {
                    throw new IllegalArgumentException("Employee not found.");
                }
                if (!Boolean.TRUE.equals(employee.getIsActive())) {
                    throw new IllegalStateException("Inactive employee cannot register a payment.");
                }

                Apartment apartment = monthlyPayment.getApartment();
                Building building = apartment.getBuilding();
                Company buildingCompany = building.getCompany();
                if (!employee.getCompany().getId().equals(buildingCompany.getId())) {
                    throw new IllegalStateException(
                            "Employee must belong to the company that services the building.");
                }

                monthlyPayment.setEmployee(employee);
                monthlyPayment.setPaymentDate(validPaymentDate);
                monthlyPayment.setPaymentMethod(paymentMethod);

                exportDto = toExportDto(monthlyPayment, buildingCompany, building, apartment, employee);
                transaction.commit();
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }

        try {
            paidFeeCsvWriter.appendPayment(exportDto);
        } catch (IOException e) {
            throw new PaymentExportException(
                    "Payment with ID " + monthlyPaymentId
                            + " was saved to the database, but exporting to CSV failed ("
                            + paidFeeCsvWriter.getFilePath() + ").",
                    e);
        }
    }

    @Override
    public List<MonthlyPaymentDto> getUnpaidMonthlyPayments() {
        try (Session session = sessionFactory.openSession()) {
            return monthlyPaymentDao.readAll(session).stream()
                    .filter(payment -> !isPaid(payment))
                    .map(this::toDto)
                    .toList();
        }
    }

    @Override
    public List<MonthlyPaymentDto> getPaidMonthlyPayments() {
        try (Session session = sessionFactory.openSession()) {
            return monthlyPaymentDao.readAll(session).stream()
                    .filter(this::isPaid)
                    .map(this::toDto)
                    .toList();
        }
    }

    private MonthlyPayment buildUnpaidMonthlyPayment(
            Apartment apartment,
            LocalDate normalizedMonth,
            BigDecimal totalAmount) {
        MonthlyPayment monthlyPayment = new MonthlyPayment();
        monthlyPayment.setApartment(apartment);
        monthlyPayment.setEmployee(null);
        monthlyPayment.setChargeMonth(normalizedMonth);
        monthlyPayment.setTotalAmount(totalAmount);
        monthlyPayment.setPaymentDate(null);
        monthlyPayment.setPaymentMethod(null);
        return monthlyPayment;
    }

    private BigDecimal computeMonthlyFee(Apartment apartment, LocalDate normalizedMonth) {
        return buildFeeBreakdown(apartment, normalizedMonth).getTotalAmount();
    }

    private MonthlyFeeBreakdownDto buildFeeBreakdown(Apartment apartment, LocalDate normalizedMonth) {
        Building building = apartment.getBuilding();
        BigDecimal areaFee = apartment.getArea()
                .multiply(building.getPricePerSquareMeter())
                .setScale(2, RoundingMode.HALF_UP);

        long eligibleResidents = 0;
        Set<Resident> residents = apartment.getResidents();
        if (residents != null) {
            for (Resident resident : residents) {
                if (isEligibleForResidentFee(resident, normalizedMonth)) {
                    eligibleResidents++;
                }
            }
        }
        BigDecimal residentsFee = building.getResidentFee()
                .multiply(BigDecimal.valueOf(eligibleResidents))
                .setScale(2, RoundingMode.HALF_UP);

        int petCount = apartment.getPetCount() == null ? 0 : apartment.getPetCount();
        BigDecimal petsFee = building.getPetFee()
                .multiply(BigDecimal.valueOf(petCount))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal total = areaFee.add(residentsFee).add(petsFee).setScale(2, RoundingMode.HALF_UP);
        if (total.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalStateException("Calculated monthly fee exceeds maximum allowed amount.");
        }
        return new MonthlyFeeBreakdownDto(
                apartment.getId(),
                apartment.getApartmentNumber(),
                building.getAddress(),
                normalizedMonth,
                apartment.getArea(),
                building.getPricePerSquareMeter(),
                areaFee,
                eligibleResidents,
                building.getResidentFee(),
                residentsFee,
                petCount,
                building.getPetFee(),
                petsFee,
                total);
    }

    private boolean isEligibleForResidentFee(Resident resident, LocalDate referenceDate) {
        if (!Boolean.TRUE.equals(resident.getUsesElevator()) || resident.getBirthDate() == null) {
            return false;
        }
        int age = Period.between(resident.getBirthDate(), referenceDate).getYears();
        return age > ELEVATOR_FEE_MIN_EXCLUSIVE_AGE;
    }

    private void ensureNoDuplicateChargeMonth(
            Apartment apartment,
            LocalDate normalizedMonth,
            Long excludedPaymentId) {
        if (hasChargeForMonth(apartment, normalizedMonth, excludedPaymentId)) {
            throw new IllegalStateException(
                    "A monthly fee already exists for apartment " + apartment.getApartmentNumber()
                            + " for billing month " + normalizedMonth + ".");
        }
    }

    private boolean hasChargeForMonth(Apartment apartment, LocalDate normalizedMonth, Long excludedPaymentId) {
        Set<MonthlyPayment> payments = apartment.getMonthlyPayments();
        if (payments == null || payments.isEmpty()) {
            return false;
        }
        for (MonthlyPayment existing : payments) {
            if (excludedPaymentId != null && excludedPaymentId.equals(existing.getId())) {
                continue;
            }
            if (existing.getChargeMonth() != null
                    && existing.getChargeMonth().withDayOfMonth(1).equals(normalizedMonth)) {
                return true;
            }
        }
        return false;
    }

    private boolean isPaid(MonthlyPayment payment) {
        return payment.getPaymentDate() != null
                || payment.getPaymentMethod() != null
                || payment.getEmployee() != null;
    }

    private MonthlyPaymentDto toDto(MonthlyPayment payment) {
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

    private PaidFeeExportDto toExportDto(
            MonthlyPayment payment,
            Company company,
            Building building,
            Apartment apartment,
            Employee employee) {
        String employeeFullName = employee.getFirstName() + " " + employee.getLastName();
        return new PaidFeeExportDto(
                company.getName(),
                employeeFullName,
                building.getAddress(),
                apartment.getApartmentNumber(),
                payment.getTotalAmount(),
                payment.getPaymentDate());
    }

    private LocalDate normalizeChargeMonth(LocalDate chargeMonth) {
        if (chargeMonth == null) {
            throw new IllegalArgumentException("Charge month is required.");
        }
        return chargeMonth.withDayOfMonth(1);
    }

    private LocalDate requirePaymentDate(LocalDate paymentDate) {
        if (paymentDate == null) {
            throw new IllegalArgumentException("Payment date is required.");
        }
        if (paymentDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Payment date cannot be in the future.");
        }
        return paymentDate;
    }

    private BigDecimal requireAmount(BigDecimal value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        if (value.signum() < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative.");
        }
        try {
            BigDecimal scaled = value.setScale(2, RoundingMode.UNNECESSARY);
            if (scaled.compareTo(MAX_AMOUNT) > 0) {
                throw new IllegalArgumentException(fieldName + " must be at most 99999999.99.");
            }
            return scaled;
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(fieldName + " must have at most 2 decimal places.");
        }
    }

    private void requireId(Long id, String fieldName) {
        if (id == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }
}
