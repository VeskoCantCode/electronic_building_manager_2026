package org.informatics.service;

import org.informatics.dto.CompanyDto;

import java.math.BigDecimal;
import java.util.List;

public interface CompanyService {
    Long createCompany(String name, String address, String phone, String email);

    CompanyDto getCompany(Long id);

    List<CompanyDto> getAllCompanies();

    void updateCompany(Long id, String name, String address, String phone, String email);

    void deleteCompany(Long id);

    List<CompanyDto> getCompaniesSortedByRevenue();

    List<CompanyDto> getCompaniesByMinRevenue(BigDecimal minRevenue);
}
