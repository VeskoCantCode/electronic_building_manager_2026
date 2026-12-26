package org.informatics.service.impl;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.informatics.dao.ApartmentDao;
import org.informatics.dao.BuildingDao;
import org.informatics.data.Apartment;
import org.informatics.data.Building;
import org.informatics.dto.ApartmentDto;
import org.informatics.service.ApartmentService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;

public class ApartmentServiceImpl implements ApartmentService {
    private static final BigDecimal MAX_AREA = new BigDecimal("999999.99");

    private final ApartmentDao apartmentDao;
    private final BuildingDao buildingDao;
    private final SessionFactory sessionFactory;

    public ApartmentServiceImpl(ApartmentDao apartmentDao, BuildingDao buildingDao, SessionFactory sessionFactory) {
        this.apartmentDao = apartmentDao;
        this.buildingDao = buildingDao;
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Long createApartment(
            Long buildingId,
            String ownerName,
            String apartmentNumber,
            Integer floor,
            BigDecimal area,
            Integer petCount,
            Boolean isAvailable) {
        requireId(buildingId, "Building id");
        String validOwnerName = requireText(ownerName, "Owner name", 100);
        String validApartmentNumber = requireText(apartmentNumber, "Apartment number", 10);
        BigDecimal validArea = requireArea(area);
        Integer validPetCount = requirePetCount(petCount);
        Boolean validAvailability = requireAvailability(isAvailable);

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Building building = buildingDao.readById(session, buildingId);
                if (building == null) {
                    throw new IllegalArgumentException("Building not found.");
                }
                requireFloor(floor, building);
                ensureUniqueApartmentNumber(building, validApartmentNumber, null);

                Apartment apartment = new Apartment();
                apartment.setBuilding(building);
                apartment.setOwnerName(validOwnerName);
                apartment.setApartmentNumber(validApartmentNumber);
                apartment.setFloor(floor);
                apartment.setArea(validArea);
                apartment.setPetCount(validPetCount);
                apartment.setIsAvailable(validAvailability);

                apartmentDao.create(session, apartment);
                transaction.commit();
                return apartment.getId();
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    @Override
    public ApartmentDto getApartment(Long id) {
        requireId(id, "Apartment id");
        try (Session session = sessionFactory.openSession()) {
            Apartment apartment = apartmentDao.readById(session, id);
            if (apartment == null) {
                throw new IllegalArgumentException("Apartment not found.");
            }
            return toDto(apartment);
        }
    }

    @Override
    public List<ApartmentDto> getAllApartments() {
        try (Session session = sessionFactory.openSession()) {
            return apartmentDao.readAll(session).stream()
                    .map(this::toDto)
                    .toList();
        }
    }

    @Override
    public void updateApartment(
            Long id,
            String ownerName,
            String apartmentNumber,
            Integer floor,
            BigDecimal area,
            Integer petCount,
            Boolean isAvailable) {
        requireId(id, "Apartment id");
        String validOwnerName = requireText(ownerName, "Owner name", 100);
        String validApartmentNumber = requireText(apartmentNumber, "Apartment number", 10);
        BigDecimal validArea = requireArea(area);
        Integer validPetCount = requirePetCount(petCount);
        Boolean validAvailability = requireAvailability(isAvailable);

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Apartment apartment = apartmentDao.readById(session, id);
                if (apartment == null) {
                    throw new IllegalArgumentException("Apartment not found.");
                }
                requireFloor(floor, apartment.getBuilding());
                ensureUniqueApartmentNumber(apartment.getBuilding(), validApartmentNumber, id);

                Apartment updatedApartment = new Apartment();
                updatedApartment.setOwnerName(validOwnerName);
                updatedApartment.setApartmentNumber(validApartmentNumber);
                updatedApartment.setFloor(floor);
                updatedApartment.setArea(validArea);
                updatedApartment.setPetCount(validPetCount);
                updatedApartment.setIsAvailable(validAvailability);
                apartmentDao.update(session, id, updatedApartment);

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
    public void deleteApartment(Long id) {
        requireId(id, "Apartment id");
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Apartment apartment = apartmentDao.readById(session, id);
                if (apartment == null) {
                    throw new IllegalArgumentException("Apartment not found.");
                }
                if (apartment.getResidents() != null && !apartment.getResidents().isEmpty()) {
                    throw new IllegalStateException(
                            "Apartment cannot be deleted because residents are registered in it.");
                }
                if (apartment.getMonthlyPayments() != null && !apartment.getMonthlyPayments().isEmpty()) {
                    throw new IllegalStateException(
                            "Apartment cannot be deleted because payments are recorded for it.");
                }

                apartmentDao.delete(session, id);
                transaction.commit();
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    private ApartmentDto toDto(Apartment apartment) {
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

    private void requireFloor(Integer floor, Building building) {
        if (floor == null || floor < 1) {
            throw new IllegalArgumentException("Floor must be at least 1.");
        }
        if (building.getFloors() != null && floor > building.getFloors()) {
            throw new IllegalArgumentException("Floor cannot be greater than the number of floors in the building.");
        }
    }

    private void ensureUniqueApartmentNumber(Building building, String apartmentNumber, Long excludedApartmentId) {
        Set<Apartment> apartments = building.getApartments();
        if (apartments == null || apartments.isEmpty()) {
            return;
        }
        for (Apartment existing : apartments) {
            if (excludedApartmentId != null && excludedApartmentId.equals(existing.getId())) {
                continue;
            }
            if (existing.getApartmentNumber() != null
                    && existing.getApartmentNumber().equalsIgnoreCase(apartmentNumber)) {
                throw new IllegalStateException(
                        "An apartment with number " + apartmentNumber + " already exists in this building.");
            }
        }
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

    private BigDecimal requireArea(BigDecimal area) {
        if (area == null) {
            throw new IllegalArgumentException("Area is required.");
        }
        if (area.signum() <= 0) {
            throw new IllegalArgumentException("Area must be greater than 0.");
        }
        try {
            BigDecimal scaled = area.setScale(2, RoundingMode.UNNECESSARY);
            if (scaled.compareTo(MAX_AREA) > 0) {
                throw new IllegalArgumentException("Area must be at most 999999.99.");
            }
            return scaled;
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Area must have at most 2 decimal places.");
        }
    }

    private Integer requirePetCount(Integer petCount) {
        if (petCount == null || petCount < 0) {
            throw new IllegalArgumentException("Pet count cannot be negative.");
        }
        return petCount;
    }

    private Boolean requireAvailability(Boolean isAvailable) {
        if (isAvailable == null) {
            throw new IllegalArgumentException("Availability is required.");
        }
        return isAvailable;
    }

    private void requireId(Long id, String fieldName) {
        if (id == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }
}
