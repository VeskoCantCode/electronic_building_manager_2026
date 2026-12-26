package org.informatics.service.impl;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.informatics.dao.BuildingDao;
import org.informatics.dao.CompanyDao;
import org.informatics.dao.EmployeeDao;
import org.informatics.data.Apartment;
import org.informatics.data.Building;
import org.informatics.data.Company;
import org.informatics.data.Employee;
import org.informatics.dto.BuildingDto;
import org.informatics.service.BuildingService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;

public class BuildingServiceImpl implements BuildingService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999.99");

    private final BuildingDao buildingDao;
    private final CompanyDao companyDao;
    private final EmployeeDao employeeDao;
    private final SessionFactory sessionFactory;

    public BuildingServiceImpl(
            BuildingDao buildingDao,
            CompanyDao companyDao,
            EmployeeDao employeeDao,
            SessionFactory sessionFactory) {
        this.buildingDao = buildingDao;
        this.companyDao = companyDao;
        this.employeeDao = employeeDao;
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Long createBuilding(
            Long companyId,
            String address,
            Integer floors,
            BigDecimal commonArea,
            BigDecimal pricePerSquareMeter,
            BigDecimal residentFee,
            BigDecimal petFee) {
        requireId(companyId, "Company id");
        String validAddress = requireText(address, "Address", 100);
        Integer validFloors = requireFloors(floors);
        BigDecimal validCommonArea = requireAmount(commonArea, "Common area");
        BigDecimal validPricePerSquareMeter = requireAmount(pricePerSquareMeter, "Price per square meter");
        BigDecimal validResidentFee = requireAmount(residentFee, "Resident fee");
        BigDecimal validPetFee = requireAmount(petFee, "Pet fee");

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Company company = companyDao.readById(session, companyId);
                if (company == null) {
                    throw new IllegalArgumentException("Company not found.");
                }

                Building building = new Building();
                building.setCompany(company);
                building.setEmployee(findEmployeeWithFewestBuildings(company));
                building.setAddress(validAddress);
                building.setFloors(validFloors);
                building.setCommonArea(validCommonArea);
                building.setPricePerSquareMeter(validPricePerSquareMeter);
                building.setResidentFee(validResidentFee);
                building.setPetFee(validPetFee);
                building.setIsActive(true);

                buildingDao.create(session, building);
                transaction.commit();
                return building.getId();
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    @Override
    public BuildingDto getBuilding(Long id) {
        requireId(id, "Building id");
        try (Session session = sessionFactory.openSession()) {
            Building building = buildingDao.readById(session, id);
            if (building == null) {
                throw new IllegalArgumentException("Building not found.");
            }
            return toDto(building);
        }
    }

    @Override
    public List<BuildingDto> getAllBuildings() {
        try (Session session = sessionFactory.openSession()) {
            return buildingDao.readAll(session).stream()
                    .map(this::toDto)
                    .toList();
        }
    }

    @Override
    public void updateBuilding(
            Long id,
            String address,
            Integer floors,
            BigDecimal commonArea,
            BigDecimal pricePerSquareMeter,
            BigDecimal residentFee,
            BigDecimal petFee,
            Boolean isActive) {
        requireId(id, "Building id");
        String validAddress = requireText(address, "Address", 100);
        Integer validFloors = requireFloors(floors);
        BigDecimal validCommonArea = requireAmount(commonArea, "Common area");
        BigDecimal validPricePerSquareMeter = requireAmount(pricePerSquareMeter, "Price per square meter");
        BigDecimal validResidentFee = requireAmount(residentFee, "Resident fee");
        BigDecimal validPetFee = requireAmount(petFee, "Pet fee");
        if (isActive == null) {
            throw new IllegalArgumentException("Active status is required.");
        }

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Building existingBuilding = buildingDao.readById(session, id);
                if (existingBuilding == null) {
                    throw new IllegalArgumentException("Building not found.");
                }
                ensureFloorsAccommodateApartments(existingBuilding, validFloors);

                Building updatedBuilding = new Building();
                updatedBuilding.setAddress(validAddress);
                updatedBuilding.setFloors(validFloors);
                updatedBuilding.setCommonArea(validCommonArea);
                updatedBuilding.setPricePerSquareMeter(validPricePerSquareMeter);
                updatedBuilding.setResidentFee(validResidentFee);
                updatedBuilding.setPetFee(validPetFee);
                updatedBuilding.setIsActive(isActive);
                buildingDao.update(session, id, updatedBuilding);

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
    public void deleteBuilding(Long id) {
        requireId(id, "Building id");
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Building building = buildingDao.readById(session, id);
                if (building == null) {
                    throw new IllegalArgumentException("Building not found.");
                }
                if (building.getApartments() != null && !building.getApartments().isEmpty()) {
                    throw new IllegalStateException(
                            "Building cannot be deleted because apartments are registered in it.");
                }

                buildingDao.delete(session, id);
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
    public void assignBuildingToCompany(Long buildingId, Long companyId) {
        requireId(buildingId, "Building id");
        requireId(companyId, "Company id");

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Building building = buildingDao.readById(session, buildingId);
                if (building == null) {
                    throw new IllegalArgumentException("Building not found.");
                }
                Company company = companyDao.readById(session, companyId);
                if (company == null) {
                    throw new IllegalArgumentException("Company not found.");
                }

                if (!company.getId().equals(building.getCompany().getId())) {
                    building.setCompany(company);
                    building.setEmployee(findEmployeeWithFewestBuildings(company));
                }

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
    public void assignEmployeeToBuilding(Long buildingId, Long employeeId) {
        requireId(buildingId, "Building id");
        requireId(employeeId, "Employee id");

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Building building = buildingDao.readById(session, buildingId);
                if (building == null) {
                    throw new IllegalArgumentException("Building not found.");
                }
                Employee employee = employeeDao.readById(session, employeeId);
                if (employee == null) {
                    throw new IllegalArgumentException("Employee not found.");
                }
                if (!employee.getCompany().getId().equals(building.getCompany().getId())) {
                    throw new IllegalStateException(
                            "Employee must belong to the company that services the building.");
                }
                if (!Boolean.TRUE.equals(employee.getIsActive())) {
                    throw new IllegalStateException("Inactive employee cannot be assigned to a building.");
                }

                building.setEmployee(employee);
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
    public List<BuildingDto> getBuildingsByEmployee(Long employeeId) {
        requireId(employeeId, "Employee id");
        try (Session session = sessionFactory.openSession()) {
            Employee employee = employeeDao.readById(session, employeeId);
            if (employee == null) {
                throw new IllegalArgumentException("Employee not found.");
            }
            return toDtoList(employee.getBuildings());
        }
    }

    private Employee findEmployeeWithFewestBuildings(Company company) {
        Set<Employee> employees = company.getEmployees();
        Employee selected = null;
        int selectedCount = Integer.MAX_VALUE;

        if (employees != null) {
            for (Employee candidate : employees) {
                if (!Boolean.TRUE.equals(candidate.getIsActive())) {
                    continue;
                }
                int assignedBuildings = candidate.getBuildings() == null ? 0 : candidate.getBuildings().size();
                boolean fewerBuildings = assignedBuildings < selectedCount;
                boolean sameCountAndLowerId = assignedBuildings == selectedCount
                        && (selected == null || candidate.getId() < selected.getId());
                if (selected == null || fewerBuildings || sameCountAndLowerId) {
                    selected = candidate;
                    selectedCount = assignedBuildings;
                }
            }
        }

        if (selected == null) {
            throw new IllegalStateException("Company has no active employee who can be assigned to the building.");
        }
        return selected;
    }

    private List<BuildingDto> toDtoList(Set<Building> buildings) {
        if (buildings == null || buildings.isEmpty()) {
            return List.of();
        }
        return buildings.stream()
                .map(this::toDto)
                .toList();
    }

    private BuildingDto toDto(Building building) {
        Company company = building.getCompany();
        Employee employee = building.getEmployee();
        int apartmentCount = 0;
        BigDecimal totalApartmentArea = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        Set<Apartment> apartments = building.getApartments();
        if (apartments != null) {
            for (Apartment apartment : apartments) {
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

    private Integer requireFloors(Integer floors) {
        if (floors == null || floors < 1) {
            throw new IllegalArgumentException("Floors must be at least 1.");
        }
        return floors;
    }

    private void ensureFloorsAccommodateApartments(Building building, Integer newFloors) {
        Set<Apartment> apartments = building.getApartments();
        if (apartments == null || apartments.isEmpty()) {
            return;
        }
        for (Apartment apartment : apartments) {
            if (apartment.getFloor() != null && apartment.getFloor() > newFloors) {
                throw new IllegalStateException(
                        "Building floors cannot be reduced below existing apartment floor " + apartment.getFloor() + ".");
            }
        }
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
