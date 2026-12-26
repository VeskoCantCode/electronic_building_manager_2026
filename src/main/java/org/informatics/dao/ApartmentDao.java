package org.informatics.dao;

import org.hibernate.Session;
import org.informatics.data.Apartment;


import java.util.List;

public class ApartmentDao extends GenericDaoImpl<Apartment, Long> {
    public ApartmentDao(Class<Apartment> entityClass) {
        super(entityClass);
    }

    //CREATE
    @Override
    public void create(Session session, Apartment apartment) {
        super.create(session, apartment);
    }

    //READ
    @Override
    public Apartment readById(Session session, Long id) {
        return super.readById(session, id);
    }

    @Override
    public List<Apartment> readAll(Session session) {
        return super.readAll(session);
    }

    //UPDATE
    @Override
    public void update(Session session, Long id, Apartment apartment) {
        super.update(session, id, apartment);
    }

    //DELETE
    @Override
    public void delete(Session session, Long id) {
        super.delete(session, id);
    }

    @Override
    protected void updateFields(Apartment existingApartment, Apartment newApartment) {
        existingApartment.setOwnerName(newApartment.getOwnerName());
        existingApartment.setApartmentNumber(newApartment.getApartmentNumber());
        existingApartment.setFloor(newApartment.getFloor());
        existingApartment.setArea(newApartment.getArea());
        existingApartment.setPetCount(newApartment.getPetCount());
        existingApartment.setIsAvailable(newApartment.getIsAvailable());
    }
}
