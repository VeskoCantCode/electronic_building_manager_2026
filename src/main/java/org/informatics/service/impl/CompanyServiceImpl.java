package org.informatics.service.impl;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.informatics.dao.CompanyDao;
import org.informatics.data.Apartment;
import org.informatics.data.Building;
import org.informatics.data.Company;
import org.informatics.data.MonthlyPayment;
import org.informatics.dto.CompanyDto;
import org.informatics.service.CompanyService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class CompanyServiceImpl implements CompanyService {
    private static final Comparator<CompanyDto> BY_REVENUE_DESC = Comparator
            .comparing(CompanyDto::getCollectedRevenue)
            .reversed()
            .thenComparing(CompanyDto::getName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(CompanyDto::getId);

    private final CompanyDao companyDao;
    private final SessionFactory sessionFactory;

    public CompanyServiceImpl(CompanyDao companyDao, SessionFactory sessionFactory) {
        this.companyDao = companyDao;
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Long createCompany(String name, String address, String phone, String email) {
        String validName = requireText(name, "Company name", 255);
        String validAddress = requireText(address, "Address", 100);
        String validPhone = requireText(phone, "Phone", 20);
        String validEmail = requireText(email, "Email", 50);

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Company company = new Company();
                company.setName(validName);
                company.setAddress(validAddress);
                company.setPhone(validPhone);
                company.setEmail(validEmail);

                companyDao.create(session, company);
                transaction.commit();
                return company.getId();
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    @Override
    public CompanyDto getCompany(Long id) {
        requireId(id, "Company id");
        try (Session session = sessionFactory.openSession()) {
            Company company = companyDao.readById(session, id);
            if (company == null) {
                throw new IllegalArgumentException("Company not found.");
            }
            return toDto(company);
        }
    }

    @Override
    public List<CompanyDto> getAllCompanies() {
        try (Session session = sessionFactory.openSession()) {
            return companyDao.readAll(session).stream()
                    .map(this::toDto)
                    .toList();
        }
    }

    @Override
    public void updateCompany(Long id, String name, String address, String phone, String email) {
        requireId(id, "Company id");
        String validName = requireText(name, "Company name", 255);
        String validAddress = requireText(address, "Address", 100);
        String validPhone = requireText(phone, "Phone", 20);
        String validEmail = requireText(email, "Email", 50);

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                if (companyDao.readById(session, id) == null) {
                    throw new IllegalArgumentException("Company not found.");
                }

                Company newCompany = new Company();
                newCompany.setName(validName);
                newCompany.setAddress(validAddress);
                newCompany.setPhone(validPhone);
                newCompany.setEmail(validEmail);
                companyDao.update(session, id, newCompany);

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
    public void deleteCompany(Long id) {
        requireId(id, "Company id");

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Company company = companyDao.readById(session, id);
                if (company == null) {
                    throw new IllegalArgumentException("Company not found.");
                }
                if (company.getEmployees() != null && !company.getEmployees().isEmpty()) {
                    throw new IllegalStateException(
                            "Company cannot be deleted because employees are assigned to it.");
                }
                if (company.getBuildings() != null && !company.getBuildings().isEmpty()) {
                    throw new IllegalStateException(
                            "Company cannot be deleted because buildings are assigned to it.");
                }

                companyDao.delete(session, id);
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
    public List<CompanyDto> getCompaniesSortedByRevenue() {
        List<CompanyDto> companies = new ArrayList<>(getAllCompanies());
        companies.sort(BY_REVENUE_DESC);
        return companies;
    }

    @Override
    public List<CompanyDto> getCompaniesByMinRevenue(BigDecimal minRevenue) {
        if (minRevenue == null) {
            throw new IllegalArgumentException("Minimum revenue is required.");
        }
        if (minRevenue.signum() < 0) {
            throw new IllegalArgumentException("Minimum revenue cannot be negative.");
        }

        return getAllCompanies().stream()
                .filter(company -> company.getCollectedRevenue().compareTo(minRevenue) >= 0)
                .sorted(BY_REVENUE_DESC)
                .toList();
    }

    private CompanyDto toDto(Company company) {
        int employeeCount = company.getEmployees() == null ? 0 : company.getEmployees().size();
        Set<Building> buildings = company.getBuildings();
        int buildingCount = buildings == null ? 0 : buildings.size();
        BigDecimal collectedRevenue = calculateCollectedRevenue(buildings);

        return new CompanyDto(
                company.getId(),
                company.getName(),
                company.getAddress(),
                company.getPhone(),
                company.getEmail(),
                employeeCount,
                buildingCount,
                collectedRevenue);
    }

    private BigDecimal calculateCollectedRevenue(Set<Building> buildings) {
        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        if (buildings == null || buildings.isEmpty()) {
            return total;
        }
        for (Building building : buildings) {
            Set<Apartment> apartments = building.getApartments();
            if (apartments == null) {
                continue;
            }
            for (Apartment apartment : apartments) {
                Set<MonthlyPayment> payments = apartment.getMonthlyPayments();
                if (payments == null) {
                    continue;
                }
                for (MonthlyPayment payment : payments) {
                    if (isPaid(payment) && payment.getTotalAmount() != null) {
                        total = total.add(payment.getTotalAmount());
                    }
                }
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private boolean isPaid(MonthlyPayment payment) {
        return payment.getPaymentDate() != null
                || payment.getPaymentMethod() != null
                || payment.getEmployee() != null;
    }

    private String requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " must be at most " + maxLength + " characters.");
        }
        return trimmed;
    }

    private void requireId(Long id, String fieldName) {
        if (id == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }
}
