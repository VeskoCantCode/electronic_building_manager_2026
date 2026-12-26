package org.informatics.dao;

import org.hibernate.Session;
import org.informatics.data.Employee;

import java.util.List;

public class EmployeeDao extends GenericDaoImpl<Employee, Long> {
    public EmployeeDao(Class<Employee> entityClass) {
        super(entityClass);
    }

    @Override
    public void create(Session session, Employee employee) {
        super.create(session, employee);
    }

    @Override
    public Employee readById(Session session, Long id) {
        return super.readById(session, id);
    }

    @Override
    public List<Employee> readAll(Session session) {
        return super.readAll(session);
    }

    @Override
    public void update(Session session, Long id, Employee employee) {
        super.update(session, id, employee);
    }

    @Override
    public void delete(Session session, Long id) {
        super.delete(session, id);
    }

    @Override
    protected void updateFields(Employee existingEmployee, Employee newEmployee) {
        existingEmployee.setBirthDate(newEmployee.getBirthDate());
        existingEmployee.setFirstName(newEmployee.getFirstName());
        existingEmployee.setLastName(newEmployee.getLastName());
        existingEmployee.setPhone(newEmployee.getPhone());
        existingEmployee.setEmail(newEmployee.getEmail());
        existingEmployee.setIsActive(newEmployee.getIsActive());
    }
}
