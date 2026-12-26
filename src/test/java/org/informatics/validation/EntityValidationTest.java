package org.informatics.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.informatics.data.Apartment;
import org.informatics.data.Building;
import org.informatics.data.Company;
import org.informatics.data.Employee;
import org.informatics.data.MonthlyPayment;
import org.informatics.data.PaymentMethod;
import org.informatics.data.Resident;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityValidationTest {
    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDownValidator() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @Test
    void validEntitiesPassBeanValidation() {
        Company company = validCompany();
        Employee employee = validEmployee(company);
        Building building = validBuilding(company, employee);
        Apartment apartment = validApartment(building);
        Resident resident = validResident(apartment);
        MonthlyPayment unpaidPayment = validUnpaidPayment(apartment);

        assertTrue(validator.validate(company).isEmpty());
        assertTrue(validator.validate(employee).isEmpty());
        assertTrue(validator.validate(building).isEmpty());
        assertTrue(validator.validate(apartment).isEmpty());
        assertTrue(validator.validate(resident).isEmpty());
        assertTrue(validator.validate(unpaidPayment).isEmpty());

        unpaidPayment.setEmployee(employee);
        unpaidPayment.setPaymentDate(LocalDate.now());
        unpaidPayment.setPaymentMethod(PaymentMethod.CARD);
        assertTrue(validator.validate(unpaidPayment).isEmpty());
    }

    @Test
    void companyRejectsInvalidEmailAndBlankName() {
        Company company = validCompany();
        company.setName("   ");
        company.setEmail("not-an-email");

        Set<ConstraintViolation<Company>> violations = validator.validate(company);
        assertTrue(hasViolationForProperty(violations, "name"));
        assertTrue(hasViolationForProperty(violations, "email"));
    }

    @Test
    void employeeRejectsFutureBirthDateAndInvalidEmail() {
        Employee employee = validEmployee(validCompany());
        employee.setBirthDate(LocalDate.now().plusDays(1));
        employee.setEmail("invalid-email");

        Set<ConstraintViolation<Employee>> violations = validator.validate(employee);
        assertTrue(hasViolationForProperty(violations, "birthDate"));
        assertTrue(hasViolationForProperty(violations, "email"));
    }

    @Test
    void buildingRejectsZeroFloorsNegativeFeesAndTooManyDecimals() {
        Company company = validCompany();
        Building building = validBuilding(company, validEmployee(company));
        building.setFloors(0);
        building.setPetFee(new BigDecimal("-1.00"));
        building.setPricePerSquareMeter(new BigDecimal("12.345"));

        Set<ConstraintViolation<Building>> violations = validator.validate(building);
        assertTrue(hasViolationForProperty(violations, "floors"));
        assertTrue(hasViolationForProperty(violations, "petFee"));
        assertTrue(hasViolationForProperty(violations, "pricePerSquareMeter"));
    }

    @Test
    void apartmentRejectsZeroAreaAndNegativePetCount() {
        Company company = validCompany();
        Building building = validBuilding(company, validEmployee(company));
        Apartment apartment = validApartment(building);
        apartment.setArea(new BigDecimal("0.00"));
        apartment.setPetCount(-1);

        Set<ConstraintViolation<Apartment>> violations = validator.validate(apartment);
        assertTrue(hasViolationForProperty(violations, "area"));
        assertTrue(hasViolationForProperty(violations, "petCount"));
    }

    @Test
    void residentRejectsBlankMiddleNameAndFutureBirthDate() {
        Company company = validCompany();
        Apartment apartment = validApartment(validBuilding(company, validEmployee(company)));
        Resident resident = validResident(apartment);
        resident.setMiddleName("");
        resident.setBirthDate(LocalDate.now().plusMonths(1));

        Set<ConstraintViolation<Resident>> violations = validator.validate(resident);
        assertTrue(hasViolationForProperty(violations, "middleName"));
        assertTrue(hasViolationForProperty(violations, "birthDate"));
    }

    @Test
    void monthlyPaymentAllowsFutureChargeMonthButRejectsFuturePaymentDateAndNegativeAmount() {
        Company company = validCompany();
        Apartment apartment = validApartment(validBuilding(company, validEmployee(company)));
        MonthlyPayment payment = validUnpaidPayment(apartment);
        payment.setChargeMonth(LocalDate.now().plusMonths(2).withDayOfMonth(1));
        assertTrue(validator.validate(payment).isEmpty());

        payment.setTotalAmount(new BigDecimal("-5.00"));
        payment.setPaymentDate(LocalDate.now().plusDays(1));
        Set<ConstraintViolation<MonthlyPayment>> violations = validator.validate(payment);
        assertFalse(violations.isEmpty());
        assertTrue(hasViolationForProperty(violations, "totalAmount"));
        assertTrue(hasViolationForProperty(violations, "paymentDate"));
    }

    private static <T> boolean hasViolationForProperty(Set<ConstraintViolation<T>> violations, String property) {
        return violations.stream().anyMatch(v -> property.equals(v.getPropertyPath().toString()));
    }

    private static Company validCompany() {
        Company company = new Company();
        company.setName("HomeCare Ltd");
        company.setAddress("10 Vitosha Blvd");
        company.setPhone("+359888123456");
        company.setEmail("office@homecare.bg");
        return company;
    }

    private static Employee validEmployee(Company company) {
        Employee employee = new Employee();
        employee.setCompany(company);
        employee.setFirstName("Ivan");
        employee.setLastName("Petrov");
        employee.setBirthDate(LocalDate.of(1990, 4, 15));
        employee.setPhone("+359888111222");
        employee.setEmail("ivan@homecare.bg");
        employee.setIsActive(true);
        return employee;
    }

    private static Building validBuilding(Company company, Employee employee) {
        Building building = new Building();
        building.setCompany(company);
        building.setEmployee(employee);
        building.setAddress("25 Graf Ignatiev St");
        building.setFloors(6);
        building.setCommonArea(new BigDecimal("120.50"));
        building.setPricePerSquareMeter(new BigDecimal("1.50"));
        building.setResidentFee(new BigDecimal("10.00"));
        building.setPetFee(new BigDecimal("5.00"));
        building.setIsActive(true);
        return building;
    }

    private static Apartment validApartment(Building building) {
        Apartment apartment = new Apartment();
        apartment.setBuilding(building);
        apartment.setOwnerName("Maria Georgieva");
        apartment.setApartmentNumber("12A");
        apartment.setFloor(3);
        apartment.setArea(new BigDecimal("82.50"));
        apartment.setPetCount(1);
        apartment.setIsAvailable(false);
        return apartment;
    }

    private static Resident validResident(Apartment apartment) {
        Resident resident = new Resident();
        resident.setApartment(apartment);
        resident.setFirstName("Maria");
        resident.setMiddleName("Ivanova");
        resident.setLastName("Georgieva");
        resident.setBirthDate(LocalDate.of(1988, 6, 12));
        resident.setUsesElevator(true);
        return resident;
    }

    private static MonthlyPayment validUnpaidPayment(Apartment apartment) {
        MonthlyPayment payment = new MonthlyPayment();
        payment.setApartment(apartment);
        payment.setChargeMonth(LocalDate.of(2026, 12, 1));
        payment.setTotalAmount(new BigDecimal("138.75"));
        return payment;
    }
}
