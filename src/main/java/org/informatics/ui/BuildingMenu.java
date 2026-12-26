package org.informatics.ui;

import org.informatics.dto.BuildingDto;
import org.informatics.service.BuildingService;
import org.informatics.service.CompanyService;

import java.math.BigDecimal;
import java.util.List;

public class BuildingMenu {
    private final BuildingService buildingService;
    private final CompanyService companyService;
    private final ConsoleInput input;

    public BuildingMenu(
            BuildingService buildingService,
            CompanyService companyService,
            ConsoleInput input) {
        this.buildingService = buildingService;
        this.companyService = companyService;
        this.input = input;
    }

    public void show() {
        while (true) {
            input.printHeader("Manage Buildings");
            System.out.println("1. Create building (auto-assigns least-loaded active employee)");
            System.out.println("2. List all buildings");
            System.out.println("3. Update building");
            System.out.println("4. Transfer building to another company");
            System.out.println("5. Delete building");
            System.out.println("0. Back to Main Menu");

            int choice = input.readInt("Select option");
            if (choice == 0) {
                return;
            }

            ConsoleApplication.executeSafely(() -> {
                switch (choice) {
                    case 1 -> createBuilding();
                    case 2 -> ConsoleFormatter.printBuildings(buildingService.getAllBuildings());
                    case 3 -> updateBuilding();
                    case 4 -> transferToCompany();
                    case 5 -> deleteBuilding();
                    default -> System.out.println("Invalid option. Please try again.");
                }
            });
        }
    }

    private void createBuilding() {
        printCompanyChoices();
        Long companyId = input.readLong("Company ID");
        String address = input.readRequiredString("Address");
        int floors = input.readInt("Number of floors");
        BigDecimal commonArea = input.readBigDecimal("Common area (sq.m)");
        BigDecimal pricePerSqM = input.readBigDecimal("Price per square meter");
        BigDecimal residentFee = input.readBigDecimal("Resident elevator fee (>7 yrs)");
        BigDecimal petFee = input.readBigDecimal("Pet fee");

        Long id = buildingService.createBuilding(
                companyId, address, floors, commonArea, pricePerSqM, residentFee, petFee);
        BuildingDto created = buildingService.getBuilding(id);
        System.out.printf("Building created with ID: %d (auto-assigned to %s %s)%n",
                id, created.getEmployeeFirstName(), created.getEmployeeLastName());
    }

    private void updateBuilding() {
        printBuildingChoices();
        Long id = input.readLong("Building ID");
        String address = input.readRequiredString("Address");
        int floors = input.readInt("Number of floors");
        BigDecimal commonArea = input.readBigDecimal("Common area (sq.m)");
        BigDecimal pricePerSqM = input.readBigDecimal("Price per square meter");
        BigDecimal residentFee = input.readBigDecimal("Resident elevator fee (>7 yrs)");
        BigDecimal petFee = input.readBigDecimal("Pet fee");
        boolean isActive = input.readBoolean("Is active?");

        buildingService.updateBuilding(
                id, address, floors, commonArea, pricePerSqM, residentFee, petFee, isActive);
        System.out.println("Building updated.");
    }

    private void transferToCompany() {
        printBuildingChoices();
        Long buildingId = input.readLong("Building ID");
        printCompanyChoices();
        Long companyId = input.readLong("Target Company ID");
        buildingService.assignBuildingToCompany(buildingId, companyId);
        BuildingDto updated = buildingService.getBuilding(buildingId);
        System.out.printf("Building transferred to %s (assigned to %s %s).%n",
                updated.getCompanyName(), updated.getEmployeeFirstName(), updated.getEmployeeLastName());
    }

    private void deleteBuilding() {
        printBuildingChoices();
        Long id = input.readLong("Building ID to delete");
        buildingService.deleteBuilding(id);
        System.out.println("Building deleted.");
    }

    private void printCompanyChoices() {
        var companies = companyService.getAllCompanies();
        if (companies.isEmpty()) {
            System.out.println("No companies found.");
            return;
        }
        System.out.println("Available companies:");
        companies.forEach(c -> System.out.printf("  [%d] %s%n", c.getId(), c.getName()));
    }

    private void printBuildingChoices() {
        List<BuildingDto> buildings = buildingService.getAllBuildings();
        if (buildings.isEmpty()) {
            System.out.println("No buildings found.");
            return;
        }
        System.out.println("Available buildings:");
        for (BuildingDto building : buildings) {
            System.out.printf("  [%d] %s (company: %s, employee: %s %s, floors: %d, apts: %d)%n",
                    building.getId(),
                    building.getAddress(),
                    building.getCompanyName(),
                    building.getEmployeeFirstName(),
                    building.getEmployeeLastName(),
                    building.getFloors(),
                    building.getApartmentCount());
        }
    }
}
