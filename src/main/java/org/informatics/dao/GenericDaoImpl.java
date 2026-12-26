package org.informatics.dao;

import org.hibernate.Session;

import java.util.List;

public abstract class GenericDaoImpl<T, ID> implements GenericDao<T, ID> {
    protected final Class<T> entityClass;


    public GenericDaoImpl(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    @Override
    public void create(Session session, T entity) {
        session.persist(entity);
    }

    @Override
    public T readById(Session session, ID id) {
        return session.find(entityClass, id);
    }

    @Override
    public List<T> readAll(Session session) {
        return session.createQuery("SELECT e FROM " + entityClass.getSimpleName() + " e", entityClass).getResultList();
    }

    @Override
    public void update(Session session, ID id, T newEntity) {
        T existingEntity = session.find(entityClass, id);
        if (existingEntity == null) {
            throw new IllegalArgumentException("Entity with ID " + id + " not found.");
        }
        updateFields(existingEntity, newEntity);
    }

    @Override
    public void delete(Session session, ID id) {
        T existingEntity = session.find(entityClass, id);
        if (existingEntity == null) {
            throw new IllegalArgumentException("Entity with ID " + id + " not found.");
        }
        session.remove(existingEntity);
    }

    protected abstract void updateFields(T existingEntity, T newEntity);
}
