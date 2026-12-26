package org.informatics.ui;

import org.informatics.dto.ResidentDto;
import org.informatics.service.ApartmentService;
import org.informatics.service.BuildingService;
import org.informatics.service.ResidentService;

import java.time.LocalDate;
import java.util.List;

public class ResidentMenu {
    private final ResidentService residentService;
    private final ApartmentService apartmentService;
    private final BuildingService buildingService;
    private final ConsoleInput input;

    public ResidentMenu(
            ResidentService residentService,
            ApartmentService apartmentService,
            BuildingService buildingService,
            ConsoleInput input) {
        this.residentService = residentService;
        this.apartmentService = apartmentService;
        this.buildingService = buildingService;
        this.input = input;
    }

    public void show() {
        while (true) {
            input.printHeader("Manage Residents");
            System.out.println("1. Register resident");
            System.out.println("2. List all residents");
            System.out.println("3. Update resident");
            System.out.println("4. Delete resident");
            System.out.println("5. Sort building residents by name");
            System.out.println("6. Sort building residents by age");
            System.out.println("0. Back to Main Menu");

            int choice = input.readInt("Select option");
            if (choice == 0) {
                return;
            }

            ConsoleApplication.executeSafely(() -> {
                switch (choice) {
                    case 1 -> createResident();
                    case 2 -> ConsoleFormatter.printResidents(residentService.getAllResidents());
                    case 3 -> updateResident();
                    case 4 -> deleteResident();
                    case 5 -> listSortedByBuilding(true);
                    case 6 -> listSortedByBuilding(false);
                    default -> System.out.println("Invalid option. Please try again.");
                }
            });
        }
    }

    private void createResident() {
        printApartmentChoices();
        Long apartmentId = input.readLong("Apartment ID");
        String firstName = input.readRequiredString("First name");
        String middleName = input.readRequiredString("Middle name");
        String lastName = input.readRequiredString("Last name");
        LocalDate birthDate = input.readLocalDate("Birth date");
        boolean usesElevator = input.readBoolean("Uses elevator?");

        Long id = residentService.createResident(
                apartmentId, firstName, middleName, lastName, birthDate, usesElevator);
        System.out.println("Resident registered with ID: " + id);
    }

    private void updateResident() {
        printResidentChoices();
        Long id = input.readLong("Resident ID");
        String firstName = input.readRequiredString("First name");
        String middleName = input.readRequiredString("Middle name");
        String lastName = input.readRequiredString("Last name");
        LocalDate birthDate = input.readLocalDate("Birth date");
        boolean usesElevator = input.readBoolean("Uses elevator?");

        residentService.updateResident(id, firstName, middleName, lastName, birthDate, usesElevator);
        System.out.println("Resident updated.");
    }

    private void deleteResident() {
        printResidentChoices();
        Long id = input.readLong("Resident ID to delete");
        residentService.deleteResident(id);
        System.out.println("Resident deleted.");
    }

    private void listSortedByBuilding(boolean byName) {
        printBuildingChoices();
        Long buildingId = input.readLong("Building ID");
        List<ResidentDto> residents = byName
                ? residentService.getResidentsByBuildingSortedByName(buildingId)
                : residentService.getResidentsByBuildingSortedByAge(buildingId);
        ConsoleFormatter.printResidents(residents);
    }

    private void printBuildingChoices() {
        var buildings = buildingService.getAllBuildings();
        if (buildings.isEmpty()) {
            System.out.println("No buildings found.");
            return;
        }
        System.out.println("Available buildings:");
        buildings.forEach(b -> System.out.printf("  [%d] %s%n", b.getId(), b.getAddress()));
    }

    private void printApartmentChoices() {
        var apartments = apartmentService.getAllApartments();
        if (apartments.isEmpty()) {
            System.out.println("No apartments found.");
            return;
        }
        System.out.println("Available apartments:");
        apartments.forEach(a -> System.out.printf("  [%d] Apt %s @ %s (owner: %s)%n",
                a.getId(), a.getApartmentNumber(), a.getBuildingAddress(), a.getOwnerName()));
    }

    private void printResidentChoices() {
        List<ResidentDto> residents = residentService.getAllResidents();
        if (residents.isEmpty()) {
            System.out.println("No residents found.");
            return;
        }
        System.out.println("Available residents:");
        for (ResidentDto resident : residents) {
            System.out.printf("  [%d] %s %s %s (age %d, elevator: %s, Apt %s @ %s)%n",
                    resident.getId(),
                    resident.getFirstName(),
                    resident.getMiddleName(),
                    resident.getLastName(),
                    resident.getAge(),
                    resident.getUsesElevator(),
                    resident.getApartmentNumber(),
                    resident.getBuildingAddress());
        }
    }
}
