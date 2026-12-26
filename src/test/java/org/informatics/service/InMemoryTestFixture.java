package org.informatics.service;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.informatics.dao.ApartmentDao;
import org.informatics.dao.BuildingDao;
import org.informatics.dao.CompanyDao;
import org.informatics.dao.EmployeeDao;
import org.informatics.dao.MonthlyPaymentDao;
import org.informatics.dao.ResidentDao;
import org.informatics.data.Apartment;
import org.informatics.data.BaseEntity;
import org.informatics.data.Building;
import org.informatics.data.Company;
import org.informatics.data.Employee;
import org.informatics.data.MonthlyPayment;
import org.informatics.data.Resident;
import org.informatics.service.impl.ApartmentServiceImpl;
import org.informatics.service.impl.BuildingServiceImpl;
import org.informatics.service.impl.CompanyServiceImpl;
import org.informatics.service.impl.EmployeeServiceImpl;
import org.informatics.service.impl.MonthlyPaymentServiceImpl;
import org.informatics.service.impl.ReportServiceImpl;
import org.informatics.service.impl.ResidentServiceImpl;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

class InMemoryTestFixture {
    final Map<Long, Company> companies = new LinkedHashMap<>();
    final Map<Long, Employee> employees = new LinkedHashMap<>();
    final Map<Long, Building> buildings = new LinkedHashMap<>();
    final Map<Long, Apartment> apartments = new LinkedHashMap<>();
    final Map<Long, Resident> residents = new LinkedHashMap<>();
    final Map<Long, MonthlyPayment> monthlyPayments = new LinkedHashMap<>();

    final AtomicInteger sessionsOpened = new AtomicInteger();
    final AtomicInteger sessionsClosed = new AtomicInteger();
    final AtomicInteger transactionsCommitted = new AtomicInteger();
    final AtomicInteger transactionsRolledBack = new AtomicInteger();

    final CompanyDao companyDao = new InMemoryCompanyDao();
    final EmployeeDao employeeDao = new InMemoryEmployeeDao();
    final BuildingDao buildingDao = new InMemoryBuildingDao();
    final ApartmentDao apartmentDao = new InMemoryApartmentDao();
    final ResidentDao residentDao = new InMemoryResidentDao();
    final MonthlyPaymentDao monthlyPaymentDao = new InMemoryMonthlyPaymentDao();

    final SessionFactory sessionFactory = createSessionFactoryProxy();

    final CompanyService companyService;
    final EmployeeService employeeService;
    final BuildingService buildingService;
    final ApartmentService apartmentService;
    final ResidentService residentService;
    final MonthlyPaymentService monthlyPaymentService;
    final ReportService reportService;

    private final AtomicLong idSequence = new AtomicLong(1);

    InMemoryTestFixture(Path csvExportPath) {
        this.companyService = new CompanyServiceImpl(companyDao, sessionFactory);
        this.employeeService = new EmployeeServiceImpl(employeeDao, companyDao, sessionFactory);
        this.buildingService = new BuildingServiceImpl(buildingDao, companyDao, employeeDao, sessionFactory);
        this.apartmentService = new ApartmentServiceImpl(apartmentDao, buildingDao, sessionFactory);
        this.residentService = new ResidentServiceImpl(residentDao, apartmentDao, buildingDao, sessionFactory);
        this.monthlyPaymentService = new MonthlyPaymentServiceImpl(
                monthlyPaymentDao, apartmentDao, buildingDao, employeeDao, sessionFactory, csvExportPath);
        this.reportService = new ReportServiceImpl(companyDao, employeeDao, buildingDao, sessionFactory);
    }

    private SessionFactory createSessionFactoryProxy() {
        return (SessionFactory) Proxy.newProxyInstance(
                SessionFactory.class.getClassLoader(),
                new Class<?>[]{SessionFactory.class},
                (proxy, method, args) -> {
                    if ("openSession".equals(method.getName())) {
                        sessionsOpened.incrementAndGet();
                        return createSessionProxy();
                    }
                    if ("close".equals(method.getName())) {
                        return null;
                    }
                    throw new UnsupportedOperationException("Unsupported SessionFactory method: " + method.getName());
                });
    }

    private Session createSessionProxy() {
        return (Session) Proxy.newProxyInstance(
                Session.class.getClassLoader(),
                new Class<?>[]{Session.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "beginTransaction" -> createTransactionProxy();
                    case "flush" -> {
                        syncRelationships();
                        yield null;
                    }
                    case "close" -> {
                        sessionsClosed.incrementAndGet();
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(
                            "Unsupported Session method: " + method.getName());
                });
    }

    private Transaction createTransactionProxy() {
        final boolean[] active = {true};
        return (Transaction) Proxy.newProxyInstance(
                Transaction.class.getClassLoader(),
                new Class<?>[]{Transaction.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isActive" -> active[0];
                    case "commit" -> {
                        active[0] = false;
                        syncRelationships();
                        transactionsCommitted.incrementAndGet();
                        yield null;
                    }
                    case "rollback" -> {
                        active[0] = false;
                        transactionsRolledBack.incrementAndGet();
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(
                            "Unsupported Transaction method: " + method.getName());
                });
    }

    private <T extends BaseEntity> void persistEntity(Map<Long, T> store, T entity) {
        if (entity.getId() == null) {
            entity.setId(idSequence.getAndIncrement());
        }
        store.put(entity.getId(), entity);
        syncRelationships();
    }

    private <T extends BaseEntity> void deleteEntity(Map<Long, T> store, Long id) {
        if (!store.containsKey(id)) {
            throw new IllegalArgumentException("Entity with ID " + id + " not found.");
        }
        store.remove(id);
        syncRelationships();
    }

    void syncRelationships() {
        for (Company company : companies.values()) {
            company.setEmployees(new LinkedHashSet<>());
            company.setBuildings(new LinkedHashSet<>());
        }
        for (Employee employee : employees.values()) {
            employee.setBuildings(new LinkedHashSet<>());
            employee.setMonthly_payments(new LinkedHashSet<>());
        }
        for (Building building : buildings.values()) {
            building.setApartments(new LinkedHashSet<>());
        }
        for (Apartment apartment : apartments.values()) {
            apartment.setResidents(new LinkedHashSet<>());
            apartment.setMonthlyPayments(new LinkedHashSet<>());
        }

        for (Employee employee : employees.values()) {
            if (employee.getCompany() != null && companies.containsKey(employee.getCompany().getId())) {
                companies.get(employee.getCompany().getId()).getEmployees().add(employee);
            }
        }
        for (Building building : buildings.values()) {
            if (building.getCompany() != null && companies.containsKey(building.getCompany().getId())) {
                companies.get(building.getCompany().getId()).getBuildings().add(building);
            }
            if (building.getEmployee() != null && employees.containsKey(building.getEmployee().getId())) {
                employees.get(building.getEmployee().getId()).getBuildings().add(building);
            }
        }
        for (Apartment apartment : apartments.values()) {
            if (apartment.getBuilding() != null && buildings.containsKey(apartment.getBuilding().getId())) {
                buildings.get(apartment.getBuilding().getId()).getApartments().add(apartment);
            }
        }
        for (Resident resident : residents.values()) {
            if (resident.getApartment() != null && apartments.containsKey(resident.getApartment().getId())) {
                apartments.get(resident.getApartment().getId()).getResidents().add(resident);
            }
        }
        for (MonthlyPayment payment : monthlyPayments.values()) {
            if (payment.getApartment() != null && apartments.containsKey(payment.getApartment().getId())) {
                apartments.get(payment.getApartment().getId()).getMonthlyPayments().add(payment);
            }
            if (payment.getEmployee() != null && employees.containsKey(payment.getEmployee().getId())) {
                employees.get(payment.getEmployee().getId()).getMonthly_payments().add(payment);
            }
        }
    }

    private class InMemoryCompanyDao extends CompanyDao {
        InMemoryCompanyDao() {
            super(Company.class);
        }

        @Override
        public void create(Session session, Company entity) {
            persistEntity(companies, entity);
        }

        @Override
        public Company readById(Session session, Long id) {
            return companies.get(id);
        }

        @Override
        public List<Company> readAll(Session session) {
            return new ArrayList<>(companies.values());
        }

        @Override
        public void update(Session session, Long id, Company newEntity) {
            Company existing = companies.get(id);
            if (existing == null) {
                throw new IllegalArgumentException("Entity with ID " + id + " not found.");
            }
            updateFields(existing, newEntity);
        }

        @Override
        public void delete(Session session, Long id) {
            deleteEntity(companies, id);
        }
    }

    private class InMemoryEmployeeDao extends EmployeeDao {
        InMemoryEmployeeDao() {
            super(Employee.class);
        }

        @Override
        public void create(Session session, Employee entity) {
            persistEntity(employees, entity);
        }

        @Override
        public Employee readById(Session session, Long id) {
            return employees.get(id);
        }

        @Override
        public List<Employee> readAll(Session session) {
            return new ArrayList<>(employees.values());
        }

        @Override
        public void update(Session session, Long id, Employee newEntity) {
            Employee existing = employees.get(id);
            if (existing == null) {
                throw new IllegalArgumentException("Entity with ID " + id + " not found.");
            }
            updateFields(existing, newEntity);
        }

        @Override
        public void delete(Session session, Long id) {
            deleteEntity(employees, id);
        }
    }

    private class InMemoryBuildingDao extends BuildingDao {
        InMemoryBuildingDao() {
            super(Building.class);
        }

        @Override
        public void create(Session session, Building entity) {
            persistEntity(buildings, entity);
        }

        @Override
        public Building readById(Session session, Long id) {
            return buildings.get(id);
        }

        @Override
        public List<Building> readAll(Session session) {
            return new ArrayList<>(buildings.values());
        }

        @Override
        public void update(Session session, Long id, Building newEntity) {
            Building existing = buildings.get(id);
            if (existing == null) {
                throw new IllegalArgumentException("Entity with ID " + id + " not found.");
            }
            updateFields(existing, newEntity);
        }

        @Override
        public void delete(Session session, Long id) {
            deleteEntity(buildings, id);
        }
    }

    private class InMemoryApartmentDao extends ApartmentDao {
        InMemoryApartmentDao() {
            super(Apartment.class);
        }

        @Override
        public void create(Session session, Apartment entity) {
            persistEntity(apartments, entity);
        }

        @Override
        public Apartment readById(Session session, Long id) {
            return apartments.get(id);
        }

        @Override
        public List<Apartment> readAll(Session session) {
            return new ArrayList<>(apartments.values());
        }

        @Override
        public void update(Session session, Long id, Apartment newEntity) {
            Apartment existing = apartments.get(id);
            if (existing == null) {
                throw new IllegalArgumentException("Entity with ID " + id + " not found.");
            }
            updateFields(existing, newEntity);
        }

        @Override
        public void delete(Session session, Long id) {
            deleteEntity(apartments, id);
        }
    }

    private class InMemoryResidentDao extends ResidentDao {
        InMemoryResidentDao() {
            super(Resident.class);
        }

        @Override
        public void create(Session session, Resident entity) {
            persistEntity(residents, entity);
        }

        @Override
        public Resident readById(Session session, Long id) {
            return residents.get(id);
        }

        @Override
        public List<Resident> readAll(Session session) {
            return new ArrayList<>(residents.values());
        }

        @Override
        public void update(Session session, Long id, Resident newEntity) {
            Resident existing = residents.get(id);
            if (existing == null) {
                throw new IllegalArgumentException("Entity with ID " + id + " not found.");
            }
            updateFields(existing, newEntity);
        }

        @Override
        public void delete(Session session, Long id) {
            deleteEntity(residents, id);
        }
    }

    private class InMemoryMonthlyPaymentDao extends MonthlyPaymentDao {
        InMemoryMonthlyPaymentDao() {
            super(MonthlyPayment.class);
        }

        @Override
        public void create(Session session, MonthlyPayment entity) {
            persistEntity(monthlyPayments, entity);
        }

        @Override
        public MonthlyPayment readById(Session session, Long id) {
            return monthlyPayments.get(id);
        }

        @Override
        public List<MonthlyPayment> readAll(Session session) {
            return new ArrayList<>(monthlyPayments.values());
        }

        @Override
        public void update(Session session, Long id, MonthlyPayment newEntity) {
            MonthlyPayment existing = monthlyPayments.get(id);
            if (existing == null) {
                throw new IllegalArgumentException("Entity with ID " + id + " not found.");
            }
            updateFields(existing, newEntity);
        }

        @Override
        public void delete(Session session, Long id) {
            deleteEntity(monthlyPayments, id);
        }
    }
}
