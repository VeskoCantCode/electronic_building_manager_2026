package org.informatics.ui;

import org.informatics.dto.ApartmentDto;
import org.informatics.service.ApartmentService;
import org.informatics.service.BuildingService;

import java.math.BigDecimal;
import java.util.List;

public class ApartmentMenu {
    private final ApartmentService apartmentService;
    private final BuildingService buildingService;
    private final ConsoleInput input;

    public ApartmentMenu(ApartmentService apartmentService, BuildingService buildingService, ConsoleInput input) {
        this.apartmentService = apartmentService;
        this.buildingService = buildingService;
        this.input = input;
    }

    public void show() {
        while (true) {
            input.printHeader("Manage Apartments");
            System.out.println("1. Create apartment");
            System.out.println("2. List all apartments");
            System.out.println("3. Update apartment");
            System.out.println("4. Delete apartment");
            System.out.println("0. Back to Main Menu");

            int choice = input.readInt("Select option");
            if (choice == 0) {
                return;
            }

            ConsoleApplication.executeSafely(() -> {
                switch (choice) {
                    case 1 -> createApartment();
                    case 2 -> ConsoleFormatter.printApartments(apartmentService.getAllApartments());
                    case 3 -> updateApartment();
                    case 4 -> deleteApartment();
                    default -> System.out.println("Invalid option. Please try again.");
                }
            });
        }
    }

    private void createApartment() {
        printBuildingChoices();
        Long buildingId = input.readLong("Building ID");
        String ownerName = input.readRequiredString("Owner name");
        String apartmentNumber = input.readRequiredString("Apartment number");
        int floor = input.readInt("Floor");
        BigDecimal area = input.readBigDecimal("Area (sq.m)");
        int petCount = input.readInt("Pet count");
        boolean isAvailable = input.readBoolean("Is available?");

        Long id = apartmentService.createApartment(
                buildingId, ownerName, apartmentNumber, floor, area, petCount, isAvailable);
        System.out.println("Apartment created with ID: " + id);
    }

    private void updateApartment() {
        printApartmentChoices();
        Long id = input.readLong("Apartment ID");
        String ownerName = input.readRequiredString("Owner name");
        String apartmentNumber = input.readRequiredString("Apartment number");
        int floor = input.readInt("Floor");
        BigDecimal area = input.readBigDecimal("Area (sq.m)");
        int petCount = input.readInt("Pet count");
        boolean isAvailable = input.readBoolean("Is available?");

        apartmentService.updateApartment(id, ownerName, apartmentNumber, floor, area, petCount, isAvailable);
        System.out.println("Apartment updated.");
    }

    private void deleteApartment() {
        printApartmentChoices();
        Long id = input.readLong("Apartment ID to delete");
        apartmentService.deleteApartment(id);
        System.out.println("Apartment deleted.");
    }

    private void printBuildingChoices() {
        var buildings = buildingService.getAllBuildings();
        if (buildings.isEmpty()) {
            System.out.println("No buildings found.");
            return;
        }
        System.out.println("Available buildings:");
        buildings.forEach(b -> System.out.printf("  [%d] %s (floors: %d)%n",
                b.getId(), b.getAddress(), b.getFloors()));
    }

    private void printApartmentChoices() {
        List<ApartmentDto> apartments = apartmentService.getAllApartments();
        if (apartments.isEmpty()) {
            System.out.println("No apartments found.");
            return;
        }
        System.out.println("Available apartments:");
        for (ApartmentDto apt : apartments) {
            System.out.printf("  [%d] Apt %s @ %s (floor %d, owner: %s, residents: %d)%n",
                    apt.getId(),
                    apt.getApartmentNumber(),
                    apt.getBuildingAddress(),
                    apt.getFloor(),
                    apt.getOwnerName(),
                    apt.getResidentCount());
        }
    }
}
