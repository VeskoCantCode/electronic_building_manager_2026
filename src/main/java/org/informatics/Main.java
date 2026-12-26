package org.informatics;

import org.hibernate.SessionFactory;
import org.informatics.config.SessionFactoryUtil;
import org.informatics.dao.ApartmentDao;
import org.informatics.dao.BuildingDao;
import org.informatics.dao.CompanyDao;
import org.informatics.dao.EmployeeDao;
import org.informatics.dao.MonthlyPaymentDao;
import org.informatics.dao.ResidentDao;
import org.informatics.data.Apartment;
import org.informatics.data.Building;
import org.informatics.data.Company;
import org.informatics.data.Employee;
import org.informatics.data.MonthlyPayment;
import org.informatics.data.Resident;
import org.informatics.demo.SampleDataSeeder;
import org.informatics.service.ApartmentService;
import org.informatics.service.BuildingService;
import org.informatics.service.CompanyService;
import org.informatics.service.EmployeeService;
import org.informatics.service.MonthlyPaymentService;
import org.informatics.service.ReportService;
import org.informatics.service.ResidentService;
import org.informatics.service.impl.ApartmentServiceImpl;
import org.informatics.service.impl.BuildingServiceImpl;
import org.informatics.service.impl.CompanyServiceImpl;
import org.informatics.service.impl.EmployeeServiceImpl;
import org.informatics.service.impl.MonthlyPaymentServiceImpl;
import org.informatics.service.impl.ReportServiceImpl;
import org.informatics.service.impl.ResidentServiceImpl;
import org.informatics.ui.ConsoleApplication;

import java.nio.file.Path;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        SessionFactory sessionFactory = SessionFactoryUtil.getSessionFactory();
        try (Scanner scanner = new Scanner(System.in)) {
            CompanyDao companyDao = new CompanyDao(Company.class);
            EmployeeDao employeeDao = new EmployeeDao(Employee.class);
            BuildingDao buildingDao = new BuildingDao(Building.class);
            ApartmentDao apartmentDao = new ApartmentDao(Apartment.class);
            ResidentDao residentDao = new ResidentDao(Resident.class);
            MonthlyPaymentDao monthlyPaymentDao = new MonthlyPaymentDao(MonthlyPayment.class);

            CompanyService companyService = new CompanyServiceImpl(companyDao, sessionFactory);
            EmployeeService employeeService = new EmployeeServiceImpl(employeeDao, companyDao, sessionFactory);
            BuildingService buildingService = new BuildingServiceImpl(
                    buildingDao, companyDao, employeeDao, sessionFactory);
            ApartmentService apartmentService = new ApartmentServiceImpl(apartmentDao, buildingDao, sessionFactory);
            ResidentService residentService = new ResidentServiceImpl(
                    residentDao, apartmentDao, buildingDao, sessionFactory);
            MonthlyPaymentService monthlyPaymentService = new MonthlyPaymentServiceImpl(
                    monthlyPaymentDao, apartmentDao, buildingDao, employeeDao, sessionFactory, Path.of("paid_fees.csv"));
            ReportService reportService = new ReportServiceImpl(
                    companyDao, employeeDao, buildingDao, sessionFactory);

            SampleDataSeeder sampleDataSeeder = new SampleDataSeeder(
                    companyService, employeeService, buildingService,
                    apartmentService, residentService, monthlyPaymentService);

            ConsoleApplication app = new ConsoleApplication(
                    companyService, employeeService, buildingService,
                    apartmentService, residentService, monthlyPaymentService,
                    reportService, sampleDataSeeder, scanner);
            app.start();
        } finally {
            sessionFactory.close();
        }
    }
}
