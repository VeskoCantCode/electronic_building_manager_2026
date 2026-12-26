package org.informatics.dao;

import org.hibernate.Session;
import org.informatics.data.Apartment;
import org.informatics.data.Building;

import java.util.List;

public class BuildingDao extends GenericDaoImpl<Building, Long> {
    public BuildingDao(Class<Building> entityClass) {
        super(entityClass);
    }

    //CREATE
    @Override
    public void create(Session session, Building building) {
        super.create(session, building);
    }

    //READ
    @Override
    public Building readById(Session session, Long id) {
        return super.readById(session, id);
    }

    @Override
    public List<Building> readAll(Session session) {
        return super.readAll(session);
    }

    //UPDATE
    @Override
    public void update(Session session, Long id, Building building) {
        super.update(session, id, building);
    }

    //DELETE
    @Override
    public void delete(Session session, Long id) {
        super.delete(session, id);
    }

    @Override
    protected void updateFields(Building existingBuilding, Building newBuilding) {
        existingBuilding.setAddress(newBuilding.getAddress());
        existingBuilding.setFloors(newBuilding.getFloors());
        existingBuilding.setCommonArea(newBuilding.getCommonArea());
        existingBuilding.setPricePerSquareMeter(newBuilding.getPricePerSquareMeter());
        existingBuilding.setResidentFee(newBuilding.getResidentFee());
        existingBuilding.setPetFee(newBuilding.getPetFee());
        existingBuilding.setIsActive(newBuilding.getIsActive());
    }
}
