package org.informatics.service.impl;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.informatics.dao.ApartmentDao;
import org.informatics.dao.BuildingDao;
import org.informatics.dao.ResidentDao;
import org.informatics.data.Apartment;
import org.informatics.data.Building;
import org.informatics.data.Resident;
import org.informatics.dto.ResidentDto;
import org.informatics.service.ResidentService;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class ResidentServiceImpl implements ResidentService {
    private static final Comparator<ResidentDto> BY_NAME = Comparator
            .comparing(ResidentDto::getLastName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(ResidentDto::getFirstName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(ResidentDto::getMiddleName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(ResidentDto::getId);

    private static final Comparator<ResidentDto> BY_AGE = Comparator
            .comparingInt(ResidentDto::getAge)
            .thenComparing(BY_NAME);

    private final ResidentDao residentDao;
    private final ApartmentDao apartmentDao;
    private final BuildingDao buildingDao;
    private final SessionFactory sessionFactory;

    public ResidentServiceImpl(
            ResidentDao residentDao,
            ApartmentDao apartmentDao,
            BuildingDao buildingDao,
            SessionFactory sessionFactory) {
        this.residentDao = residentDao;
        this.apartmentDao = apartmentDao;
        this.buildingDao = buildingDao;
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Long createResident(
            Long apartmentId,
            String firstName,
            String middleName,
            String lastName,
            LocalDate birthDate,
            Boolean usesElevator) {
        requireId(apartmentId, "Apartment id");
        String validFirstName = requireText(firstName, "First name", 30);
        String validMiddleName = requireText(middleName, "Middle name", 30);
        String validLastName = requireText(lastName, "Last name", 30);
        LocalDate validBirthDate = requireBirthDate(birthDate);
        Boolean validUsesElevator = requireUsesElevator(usesElevator);

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Apartment apartment = apartmentDao.readById(session, apartmentId);
                if (apartment == null) {
                    throw new IllegalArgumentException("Apartment not found.");
                }

                Resident resident = new Resident();
                resident.setApartment(apartment);
                resident.setFirstName(validFirstName);
                resident.setMiddleName(validMiddleName);
                resident.setLastName(validLastName);
                resident.setBirthDate(validBirthDate);
                resident.setUsesElevator(validUsesElevator);

                residentDao.create(session, resident);
                transaction.commit();
                return resident.getId();
            } catch (RuntimeException | Error e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw e;
            }
        }
    }

    @Override
    public ResidentDto getResident(Long id) {
        requireId(id, "Resident id");
        try (Session session = sessionFactory.openSession()) {
            Resident resident = residentDao.readById(session, id);
            if (resident == null) {
                throw new IllegalArgumentException("Resident not found.");
            }
            return toDto(resident);
        }
    }

    @Override
    public List<ResidentDto> getAllResidents() {
        try (Session session = sessionFactory.openSession()) {
            return residentDao.readAll(session).stream()
                    .map(this::toDto)
                    .toList();
        }
    }

    @Override
    public void updateResident(
            Long id,
            String firstName,
            String middleName,
            String lastName,
            LocalDate birthDate,
            Boolean usesElevator) {
        requireId(id, "Resident id");
        String validFirstName = requireText(firstName, "First name", 30);
        String validMiddleName = requireText(middleName, "Middle name", 30);
        String validLastName = requireText(lastName, "Last name", 30);
        LocalDate validBirthDate = requireBirthDate(birthDate);
        Boolean validUsesElevator = requireUsesElevator(usesElevator);

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                if (residentDao.readById(session, id) == null) {
                    throw new IllegalArgumentException("Resident not found.");
                }

                Resident updatedResident = new Resident();
                updatedResident.setFirstName(validFirstName);
                updatedResident.setMiddleName(validMiddleName);
                updatedResident.setLastName(validLastName);
                updatedResident.setBirthDate(validBirthDate);
                updatedResident.setUsesElevator(validUsesElevator);
                residentDao.update(session, id, updatedResident);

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
    public void deleteResident(Long id) {
        requireId(id, "Resident id");
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                if (residentDao.readById(session, id) == null) {
                    throw new IllegalArgumentException("Resident not found.");
                }

                residentDao.delete(session, id);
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
    public void assignResidentToApartment(Long residentId, Long apartmentId) {
        requireId(residentId, "Resident id");
        requireId(apartmentId, "Apartment id");

        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Resident resident = residentDao.readById(session, residentId);
                if (resident == null) {
                    throw new IllegalArgumentException("Resident not found.");
                }
                Apartment apartment = apartmentDao.readById(session, apartmentId);
                if (apartment == null) {
                    throw new IllegalArgumentException("Apartment not found.");
                }

                if (!apartment.getId().equals(resident.getApartment().getId())) {
                    resident.setApartment(apartment);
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
    public List<ResidentDto> getResidentsByApartment(Long apartmentId) {
        requireId(apartmentId, "Apartment id");
        try (Session session = sessionFactory.openSession()) {
            Apartment apartment = apartmentDao.readById(session, apartmentId);
            if (apartment == null) {
                throw new IllegalArgumentException("Apartment not found.");
            }
            Set<Resident> residents = apartment.getResidents();
            if (residents == null || residents.isEmpty()) {
                return List.of();
            }
            return residents.stream()
                    .map(this::toDto)
                    .toList();
        }
    }

    @Override
    public List<ResidentDto> getResidentsByBuildingSortedByName(Long buildingId) {
        List<ResidentDto> residents = new ArrayList<>(loadResidentsByBuilding(buildingId));
        residents.sort(BY_NAME);
        return residents;
    }

    @Override
    public List<ResidentDto> getResidentsByBuildingSortedByAge(Long buildingId) {
        List<ResidentDto> residents = new ArrayList<>(loadResidentsByBuilding(buildingId));
        residents.sort(BY_AGE);
        return residents;
    }

    private List<ResidentDto> loadResidentsByBuilding(Long buildingId) {
        requireId(buildingId, "Building id");
        try (Session session = sessionFactory.openSession()) {
            Building building = buildingDao.readById(session, buildingId);
            if (building == null) {
                throw new IllegalArgumentException("Building not found.");
            }
            Set<Apartment> apartments = building.getApartments();
            if (apartments == null || apartments.isEmpty()) {
                return List.of();
            }

            List<ResidentDto> result = new ArrayList<>();
            for (Apartment apartment : apartments) {
                Set<Resident> residents = apartment.getResidents();
                if (residents != null) {
                    for (Resident resident : residents) {
                        result.add(toDto(resident));
                    }
                }
            }
            return result;
        }
    }

    private ResidentDto toDto(Resident resident) {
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

    private LocalDate requireBirthDate(LocalDate birthDate) {
        if (birthDate == null) {
            throw new IllegalArgumentException("Birth date is required.");
        }
        if (birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }
        return birthDate;
    }

    private Boolean requireUsesElevator(Boolean usesElevator) {
        if (usesElevator == null) {
            throw new IllegalArgumentException("Elevator usage flag is required.");
        }
        return usesElevator;
    }

    private void requireId(Long id, String fieldName) {
        if (id == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }
}
