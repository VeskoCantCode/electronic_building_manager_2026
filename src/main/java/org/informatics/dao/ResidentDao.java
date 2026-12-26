package org.informatics.dao;

import org.hibernate.Session;
import org.informatics.data.Resident;

import java.util.List;

public class ResidentDao extends GenericDaoImpl<Resident, Long> {
    public ResidentDao(Class<Resident> entityClass) {
        super(entityClass);
    }

    @Override
    public void create(Session session, Resident resident) {
        super.create(session, resident);
    }

    @Override
    public Resident readById(Session session, Long id) {
        return super.readById(session, id);
    }

    @Override
    public List<Resident> readAll(Session session) {
        return super.readAll(session);
    }

    @Override
    public void update(Session session, Long id, Resident resident) {
        super.update(session, id, resident);
    }

    @Override
    public void delete(Session session, Long id) {
        super.delete(session, id);
    }

    @Override
    protected void updateFields(Resident existingResident, Resident newResident) {
        existingResident.setFirstName(newResident.getFirstName());
        existingResident.setMiddleName(newResident.getMiddleName());
        existingResident.setLastName(newResident.getLastName());
        existingResident.setBirthDate(newResident.getBirthDate());
        existingResident.setUsesElevator(newResident.getUsesElevator());
    }
}
