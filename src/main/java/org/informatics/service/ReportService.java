package org.informatics.service;

import org.informatics.dto.BuildingApartmentsReportDto;
import org.informatics.dto.BuildingResidentsReportDto;
import org.informatics.dto.EmployeeBuildingsReportDto;
import org.informatics.dto.PaymentSummaryReportDto;

import java.util.List;

public interface ReportService {
    // 9a. Buildings serviced by each employee in a given company (count + list per employee)
    List<EmployeeBuildingsReportDto> getServicedBuildingsByCompany(Long companyId);

    // 9b. Apartments in a building (count + list)
    BuildingApartmentsReportDto getApartmentsReportByBuilding(Long buildingId);

    // 9c. Residents in a building (count + list)
    BuildingResidentsReportDto getResidentsReportByBuilding(Long buildingId);

    // 9d. Due (unpaid) amounts by company, building, and employee (count + total sum + list)
    PaymentSummaryReportDto getDuePaymentsReportByCompany(Long companyId);

    List<PaymentSummaryReportDto> getDuePaymentsReportForAllCompanies();

    PaymentSummaryReportDto getDuePaymentsReportByBuilding(Long buildingId);

    List<PaymentSummaryReportDto> getDuePaymentsReportForAllBuildings();

    PaymentSummaryReportDto getDuePaymentsReportByEmployee(Long employeeId);

    List<PaymentSummaryReportDto> getDuePaymentsReportForAllEmployees();

    // 9e. Paid amounts by company, building, and employee (count + total sum + list)
    PaymentSummaryReportDto getPaidPaymentsReportByCompany(Long companyId);

    List<PaymentSummaryReportDto> getPaidPaymentsReportForAllCompanies();

    PaymentSummaryReportDto getPaidPaymentsReportByBuilding(Long buildingId);

    List<PaymentSummaryReportDto> getPaidPaymentsReportForAllBuildings();

    PaymentSummaryReportDto getPaidPaymentsReportByEmployee(Long employeeId);

    List<PaymentSummaryReportDto> getPaidPaymentsReportForAllEmployees();
}
