# Electronic Building Manager (*Електронен домоуправител*)

A Java and Hibernate ORM application for residential property management companies to manage multi-family buildings, employees, apartments, residents, monthly maintenance fees, payment registration, reporting, and CSV export of completed payments.

---

## Table of Contents

1. [Project Overview](#project-overview)
2. [Technology Stack](#technology-stack)
3. [Architecture & Package Structure](#architecture--package-structure)
4. [Domain Model & Entities (`org.informatics.data`)](#domain-model--entities-orginformaticsdata)
5. [Data Access Layer (`org.informatics.dao`)](#data-access-layer-orginformaticsdao)
6. [Data Transfer Objects (`org.informatics.dto`)](#data-transfer-objects-orginformaticsdto)
7. [Service Layer (`org.informatics.service`)](#service-layer-orginformaticsservice)
8. [Core Business Rules & Validation](#core-business-rules--validation)
9. [CSV Payment Export & Exception Handling](#csv-payment-export--exception-handling)
10. [Configuration & Building](#configuration--building)
11. [Future Roadmap & Potential Enhancements](#future-roadmap--potential-enhancements)

---

## Project Overview

The application implements the functional requirements of the **Electronic Building Manager** (*Електронен домоуправител*) system:

1. Create, edit, and delete property management **companies**.
2. Create, edit, and delete **buildings** with address, floors, common area, fee rates, apartment count, and built-up apartment area.
3. Create, edit, and delete **apartments** (with owners) and **residents**.
4. Create, edit, and delete company **employees**.
5. Automatically assign new buildings to the active employee with the fewest buildings, allow manual reassignment, and redistribute buildings when an employee leaves or is deactivated.
6. Calculate and generate **monthly maintenance fees** per apartment or per building (once per billing month).
7. Register **fee payments** by an active company employee with payment date and payment method.
8. **Filter and sort** data:
   - Companies by collected revenue
   - Company employees by name and by number of serviced buildings
   - Building residents by name and by age
9. Generate **summary and detailed reports** (counts, totals, and lists) for:
   - Buildings serviced by each employee in a company
   - Apartments in a building
   - Residents in a building
   - Due (unpaid) amounts by company, building, and employee
   - Paid amounts by company, building, and employee
10. Export completed payment records (company, employee, building, apartment, amount paid, payment date) to a **CSV file**.

---

## Technology Stack

- **Language:** Java
- **Build Tool:** Gradle (Kotlin DSL — `build.gradle.kts`)
- **ORM / Persistence:** Hibernate ORM `7.4.17.Final` + Jakarta Persistence (JPA)
- **Database:** MySQL (`mysql-connector-j`)
- **Boilerplate Reduction:** Lombok
- **Validation:** Jakarta Validation API + Hibernate Validator (`9.1.0.Final`)
- **Logging:** Apache Log4j2
- **Testing:** JUnit 5

> The project uses plain Java and Hibernate directly without Spring Boot or Spring Data.

---

## Architecture & Package Structure

The codebase follows a classic layered architecture with clear separation of responsibilities:

```text
Application Entry / UI (Main)
        │
        ▼
Service Layer (service / service.impl)   ──► Business logic, validation, transactions, DTO mapping
        │
        ├──► Utility Layer (util / exception) ──► Post-commit CSV export
        ▼
DAO Layer (dao)                          ──► Database CRUD operations using caller-supplied Session
        │
        ▼
Entity Layer (data) & Config (config)    ──► JPA entities & Hibernate SessionFactory
        │
        ▼
MySQL Relational Database
```

### Directory Layout

```text
src/main/
├── java/org/informatics/
│   ├── Main.java                                  # Application entry point (wires DAOs, services, UI)
│   ├── ui/                                        # Interactive console menus, formatting & input helpers
│   │   ├── ConsoleApplication.java
│   │   ├── ConsoleFormatter.java
│   │   ├── ConsoleInput.java
│   │   ├── CompanyMenu.java
│   │   ├── EmployeeMenu.java
│   │   ├── BuildingMenu.java
│   │   ├── ApartmentMenu.java
│   │   ├── ResidentMenu.java
│   │   ├── MonthlyPaymentMenu.java
│   │   └── ReportMenu.java
│   ├── demo/
│   │   └── SampleDataSeeder.java                  # Presentation dataset loader (via Service layer)
│   ├── config/
│   │   └── SessionFactoryUtil.java                # Singleton Hibernate SessionFactory bootstrap
│   ├── data/                                      # JPA entities and enums
│   │   ├── BaseEntity.java
│   │   ├── Company.java
│   │   ├── Employee.java
│   │   ├── Building.java
│   │   ├── Apartment.java
│   │   ├── Resident.java
│   │   ├── MonthlyPayment.java
│   │   └── PaymentMethod.java
│   ├── dao/                                       # Generic and entity-specific DAOs
│   │   ├── GenericDao.java
│   │   ├── GenericDaoImpl.java
│   │   ├── CompanyDao.java
│   │   ├── EmployeeDao.java
│   │   ├── BuildingDao.java
│   │   ├── ApartmentDao.java
│   │   ├── ResidentDao.java
│   │   └── MonthlyPaymentDao.java
│   ├── dto/                                       # Immutable read/report/export DTOs
│   │   ├── CompanyDto.java
│   │   ├── EmployeeDto.java
│   │   ├── BuildingDto.java
│   │   ├── ApartmentDto.java
│   │   ├── ResidentDto.java
│   │   ├── MonthlyFeeBreakdownDto.java
│   │   ├── MonthlyPaymentDto.java
│   │   ├── PaidFeeExportDto.java
│   │   ├── EmployeeBuildingsReportDto.java
│   │   ├── BuildingApartmentsReportDto.java
│   │   ├── BuildingResidentsReportDto.java
│   │   └── PaymentSummaryReportDto.java
│   ├── service/                                   # Service interfaces
│   │   ├── CompanyService.java
│   │   ├── EmployeeService.java
│   │   ├── BuildingService.java
│   │   ├── ApartmentService.java
│   │   ├── ResidentService.java
│   │   ├── MonthlyPaymentService.java
│   │   └── ReportService.java
│   ├── service/impl/                              # Service implementations
│   │   ├── CompanyServiceImpl.java
│   │   ├── EmployeeServiceImpl.java
│   │   ├── BuildingServiceImpl.java
│   │   ├── ApartmentServiceImpl.java
│   │   ├── ResidentServiceImpl.java
│   │   ├── MonthlyPaymentServiceImpl.java
│   │   └── ReportServiceImpl.java
│   ├── util/
│   │   └── PaidFeeCsvWriter.java                  # CSV writer for completed payments
│   └── exception/
│       └── PaymentExportException.java            # Dedicated post-commit export exception
└── resources/
    └── hibernate.properties                       # Hibernate & MySQL connection settings
```

---

## Domain Model & Entities (`org.informatics.data`)

### Entity Relationships

```text
Company (1) ──────────< (*) Employee
Company (1) ──────────< (*) Building >──────── (1) Employee (servicing employee)
Building (1) ─────────< (*) Apartment
Apartment (1) ────────< (*) Resident
Apartment (1) ────────< (*) MonthlyPayment >── (0..1) Employee (collecting employee)
```

### Entity Classes

| Class | Table | Description & Key Attributes |
|---|---|---|
| `BaseEntity` | *(mapped superclass)* | Provides auto-generated `Long id` (`GenerationType.IDENTITY`). |
| `Company` | `company` | `name`, unique `address` (≤ 100), unique `phone` (≤ 20), unique `email` (≤ 50). Has `employees` and `buildings`. |
| `Employee` | `employee` | Belongs to `Company`. Stores `firstName`, `lastName`, `birthDate`, `phone`, unique `email`, `isActive`. Tracks assigned `buildings` and recorded `monthly_payments`. |
| `Building` | `building` | Belongs to `Company` and has one assigned `Employee`. Stores `address`, `floors`, `commonArea`, `pricePerSquareMeter`, `residentFee`, `petFee`, `isActive`, and `apartments`. |
| `Apartment` | `apartment` | Belongs to `Building`. Stores `ownerName`, `apartmentNumber`, `floor`, `area`, `petCount`, `isAvailable`, `residents`, and `monthlyPayments`. |
| `Resident` | `resident` | Belongs to `Apartment`. Stores `firstName`, `middleName`, `lastName`, `birthDate`, `usesElevator`. |
| `MonthlyPayment` | `monthly_payment` | Belongs to `Apartment` and optionally references the `Employee` who collected payment. Represents both an unpaid monthly fee (`employee`, `paymentDate`, `paymentMethod` are `null`) and a completed payment (`chargeMonth`, `totalAmount`, `employee`, `paymentDate`, `paymentMethod`). |
| `PaymentMethod` | *(enum)* | `CASH`, `CARD`, `BANK_TRANSFER`. |

### Configuration (`org.informatics.config`)

- **`SessionFactoryUtil`**: Lazily builds and provides the singleton Hibernate `SessionFactory`, registering all annotated entity classes and reading settings from `src/main/resources/hibernate.properties`.

---

## Data Access Layer (`org.informatics.dao`)

All DAOs follow a shared generic pattern and accept an open Hibernate `Session` from the service layer so transactions stay controlled by the services:

- **`GenericDao<T, ID>`**: Defines `create`, `readById`, `readAll`, `update`, and `delete`.
- **`GenericDaoImpl<T, ID>`**: Implements the generic CRUD methods using `session.persist`, `session.find`, JPQL `SELECT`, and `session.remove`, delegating field copying on updates to an abstract `updateFields(existingEntity, newEntity)` hook.
- **Concrete DAOs**: `CompanyDao`, `EmployeeDao`, `BuildingDao`, `ApartmentDao`, `ResidentDao`, `MonthlyPaymentDao` — each extends `GenericDaoImpl<..., Long>` and defines which scalar fields are updated by `updateFields`. Relationship reassignments are handled in the service layer on managed Hibernate entities via dirty checking.

---

## Data Transfer Objects (`org.informatics.dto`)

Services never expose JPA entities or Hibernate-managed lazy collections to callers. All DTOs are immutable (`final` fields with Lombok `@Getter` and `@AllArgsConstructor`) and are constructed while the Hibernate `Session` is open.

### Entity DTOs
- **`CompanyDto`**: Company fields plus `employeeCount`, `buildingCount`, and `collectedRevenue`.
- **`EmployeeDto`**: Employee fields plus `companyId`, `companyName`, and `buildingCount`.
- **`BuildingDto`**: Building fields plus `companyId`, `companyName`, assigned `employeeId`/`employeeFirstName`/`employeeLastName`, `apartmentCount`, and `totalApartmentArea`.
- **`ApartmentDto`**: Apartment fields plus `buildingId`, `buildingAddress`, and `residentCount`.
- **`ResidentDto`**: Resident fields plus `apartmentId`, `apartmentNumber`, `buildingId`, `buildingAddress`, and computed `age`.
- **`MonthlyPaymentDto`**: Monthly fee/payment fields plus `apartmentId`, `apartmentNumber`, `buildingId`, `buildingAddress`, `companyId`, `companyName`, nullable `employeeId`/`employeeFirstName`/`employeeLastName`, and boolean `paid`.

### Report & Export DTOs
- **`EmployeeBuildingsReportDto`**: Summary (`buildingCount`) and list (`List<BuildingDto>`) of buildings serviced by an employee in a company.
- **`BuildingApartmentsReportDto`**: Summary (`apartmentCount`) and list (`List<ApartmentDto>`) of apartments in a building.
- **`BuildingResidentsReportDto`**: Summary (`residentCount`) and list (`List<ResidentDto>`) of residents in a building.
- **`PaymentSummaryReportDto`**: Reusable financial report containing `entityId`, `entityName`, `paymentCount`, `totalAmount`, and `List<MonthlyPaymentDto>` for due or paid fees.
- **`MonthlyFeeBreakdownDto`**: Itemized breakdown of an apartment's calculated monthly fee (`areaFee`, `residentsFee`, `petsFee`, and `totalAmount`).
- **`PaidFeeExportDto`**: Flat export record containing `companyName`, `employeeName`, `buildingAddress`, `apartmentNumber`, `amountPaid`, and `paymentDate`.

---

## Service Layer (`org.informatics.service` & `org.informatics.service.impl`)

All service implementations receive their DAO dependencies and `SessionFactory` through constructor injection.

| Service | Implementation | Responsibilities |
|---|---|---|
| `CompanyService` | `CompanyServiceImpl` | Full CRUD, delete protection when employees/buildings exist, sorting companies by collected revenue (`getCompaniesSortedByRevenue`), and filtering by minimum revenue (`getCompaniesByMinRevenue`). |
| `EmployeeService` | `EmployeeServiceImpl` | CRUD, sorting company employees by name (`getEmployeesByCompanySortedByName`) and by serviced building count (`getEmployeesByCompanySortedByBuildingCount`), and automatic redistribution of serviced buildings when an employee is deactivated or deleted. |
| `BuildingService` | `BuildingServiceImpl` | CRUD, automatic assignment to the active company employee with the fewest buildings on creation or company transfer (`assignBuildingToCompany`), manual employee assignment (`assignEmployeeToBuilding`), floor reduction guard, delete protection when apartments exist, and listing buildings by employee. |
| `ApartmentService` | `ApartmentServiceImpl` | CRUD, floor validation against the building's floor count, unique apartment-number validation within a building, and delete protection when residents or payments exist. |
| `ResidentService` | `ResidentServiceImpl` | CRUD, apartment reassignment (`assignResidentToApartment`), listing residents by apartment, and sorting building residents by name (`getResidentsByBuildingSortedByName`) and by age (`getResidentsByBuildingSortedByAge`). |
| `MonthlyPaymentService` | `MonthlyPaymentServiceImpl` | Fee preview and itemized breakdown (`calculateMonthlyFee`, `calculateMonthlyFeeBreakdown`), creating auto-calculated unpaid monthly fees, bulk monthly fee generation for an entire building (`generateMonthlyFeesForBuilding`), updating/deleting unpaid fees, payment registration (`registerPayment`) with CSV export, and listing all, paid, or unpaid fees. |
| `ReportService` | `ReportServiceImpl` | Consolidated read-only summary + detailed reports (Requirements 9a–9e): serviced buildings per employee in a company, apartments in a building, residents in a building, and due/paid payment summaries for individual or all companies, buildings, and employees. |

---

## Core Business Rules & Validation

### Employee Workload & Building Distribution
- **New building / company transfer**: Automatically assigned to the **active** employee in the target company with the fewest currently assigned buildings (ties broken by lowest employee ID). Fails with `IllegalStateException` if the company has no active employees.
- **Employee deactivation or deletion**: All buildings assigned to that employee are redistributed to the remaining active employees in the company using the same fewest-buildings rule. Deletion is also blocked if recorded `MonthlyPayment` records reference the employee.
- **Moving an employee to another company**: Blocked while buildings are still assigned to the employee.

### Monthly Fee Calculation
For a given `Apartment` and billing month (`chargeMonth`, normalized to the 1st of the month):

```text
totalAmount = (apartment.area * building.pricePerSquareMeter)
            + (eligibleResidentCount * building.residentFee)
            + (apartment.petCount * building.petFee)
```

- A resident counts toward `eligibleResidentCount` when `usesElevator == true` **and** their age as of the normalized `chargeMonth` is strictly greater than 7 years (`age > 7`).
- Monetary results are rounded to 2 decimal places (`RoundingMode.HALF_UP`) using `BigDecimal`.
- **One charge per billing month**: Duplicate `(apartment, chargeMonth)` records are rejected on single-apartment creation/update; building-wide generation skips apartments that already have a fee for that month.

### Payment Registration & Immutability
- Registering a payment updates the existing unpaid `MonthlyPayment` record (setting `employee`, `paymentDate`, and `paymentMethod`) rather than creating a separate entity.
- The registering `Employee` must exist, be **active**, and belong to the **same `Company`** that services the apartment's building.
- Once paid, a `MonthlyPayment` cannot be paid again, updated, or deleted.

### Report Attribution for Employees
- **Due (unpaid) sums per employee**: Aggregated from unpaid fees on buildings currently serviced by that employee (since unpaid fees do not yet have a collecting employee).
- **Paid sums per employee**: Aggregated from `employee.getMonthly_payments()` (the payments recorded as collected by that employee, preserved even if buildings are later reassigned).

### Transactions & Input Validation
- Write operations open a Hibernate `Session`, begin a `Transaction`, commit on success, and roll back if active on `RuntimeException | Error`.
- Read operations open a `Session` without a write transaction and build all DTOs before closing it.
- Services validate all inputs upfront (non-null IDs, non-blank strings within column length limits, non-negative amounts with up to 2 decimal places, valid floor ranges, non-future birth and payment dates, non-null flags/enums) and throw `IllegalArgumentException` for invalid input or missing records and `IllegalStateException` for violated domain rules.

---

## CSV Payment Export & Exception Handling

- **`PaidFeeCsvWriter`** (`org.informatics.util`):
  - Writes RFC-4180 escaped UTF-8 CSV rows with header:
    ```csv
    Company,Employee,Building,Apartment,Amount Paid,Payment Date
    ```
  - Creates parent directories automatically and writes the header only when the file does not exist or is empty.
  - Accepts only `PaidFeeExportDto` (never Hibernate entities) and rejects incomplete/unpaid records.
- **Post-commit isolation**:
  - `MonthlyPaymentServiceImpl` accepts a configurable CSV `Path` via constructor injection (defaulting to `paid_fees.csv`).
  - `PaidFeeExportDto` is constructed while the Hibernate `Session` is open; the CSV append runs **after** `transaction.commit()` succeeds.
  - If file I/O fails after commit, **`PaymentExportException`** (`org.informatics.exception`) is thrown with a message noting that the payment was committed to the database while CSV export failed, so the database record is never silently treated as rolled back.

---

## Configuration & Building

### Database Configuration
Configure your MySQL connection in `src/main/resources/hibernate.properties`:

```properties
hibernate.connection.driver_class=com.mysql.cj.jdbc.Driver
hibernate.connection.url=jdbc:mysql://localhost:3306/electronic_home_manager?createDatabaseIfNotExist=true&useSSL=true
hibernate.connection.username=<your-mysql-username>
hibernate.connection.password=<your-mysql-password>
hibernate.dialect.storage_engine=innodb
hibernate.show_sql=true
hibernate.hbm2ddl.auto=update
```

### Build & Test Commands

```bash
# Build the project
./gradlew build

# Compile Java sources
./gradlew compileJava

# Run tests
./gradlew test
```

> **Entry Point:** `org.informatics.Main` wires all DAOs, Services, `SampleDataSeeder`, and `ConsoleApplication` to launch the interactive console menu (including Option `8` to load sample presentation data).

---

## Future Roadmap & Potential Enhancements

Because the business logic is decoupled from the console layer via DTOs and service interfaces, the project can be extended cleanly without rewriting the persistence core:

### 1. Visual Desktop or Web Interface
- **Interactive Dashboard (JavaFX or Web UI):** Replace or complement the console menus with a visual workspace featuring company overview cards, an interactive floor-by-floor apartment grid for each building, and color-coded `PAID` / `UNPAID` status indicators.
- **Resident Self-Service View & PDF Receipts:** Generate printable PDF payment receipts alongside the CSV accounting export and allow apartment owners to check their current balance and fee breakdown.

### 2. Richer Domain & Billing Capabilities
- **Automated Monthly Billing Cycle:** Add a scheduled billing job that automatically generates monthly fees across all active buildings on the 1st of each month.
- **Overdue Tracking & Shared Repair Funds:** Flag overdue unpaid fees past a configurable grace period, support partial payments or reserve-fund contributions (e.g., roof repairs or elevator modernization split by apartment area share), and track historical rate changes per building.
- **Role-Based Access Control:** Introduce login roles distinguishing company managers (revenue reports, staffing) from field employees (fee collection for assigned buildings).

### 3. Persistence & Query Optimization
- **Database-Side Filtering & Aggregations:** Move large-table sorting, filtering, and revenue/due `SUM` aggregations from in-memory Java streams into **JPA Criteria API** and **JPQL DTO projection** queries inside the DAOs.
- **Schema Hardening:** Add a database-level composite `@UniqueConstraint` on `(apartment_id, charge_month)` in `monthly_payment` and versioned schema migrations (e.g., Flyway) in place of `hibernate.hbm2ddl.auto=update`.

### 4. Expanded Test Coverage
- **Real-Database Integration Suite:** Add integration tests running against an ephemeral MySQL instance (via Testcontainers) or in-memory relational database to exercise full Hibernate SQL generation, foreign-key constraints, and transaction rollbacks end-to-end.
- **Concurrency & CLI Flow Tests:** Add multi-threaded tests around simultaneous payment registration / CSV file appends and scripted `Scanner` tests covering complete user journeys through `ConsoleApplication`.
