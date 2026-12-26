package org.informatics.dao;

import org.hibernate.Session;
import org.hibernate.Transaction;
import org.informatics.config.SessionFactoryUtil;
import org.informatics.data.Company;

import java.util.List;

public class CompanyDao extends GenericDaoImpl<Company, Long> {

    public CompanyDao(Class<Company> entityClass) {
        super(entityClass);
    }

    //CREATE
    @Override
    public void create(Session session, Company company) {
        super.create(session, company);
    }

    //READ
    @Override
    public Company readById(Session session, Long id) {
        return super.readById(session, id);
    }

    @Override
    public List<Company> readAll(Session session) {
        return super.readAll(session);
    }

    //UPDATE
    @Override
    public void update(Session session, Long id, Company newCompany) {
        super.update(session, id, newCompany);
    }

    //DELETE
    @Override
    public void delete(Session session, Long id) {
        super.delete(session, id);
    }

    @Override
    protected void updateFields(Company existingCompany, Company newCompany) {
        existingCompany.setName(newCompany.getName());
        existingCompany.setAddress(newCompany.getAddress());
        existingCompany.setPhone(newCompany.getPhone());
        existingCompany.setEmail(newCompany.getEmail());
    }
}
