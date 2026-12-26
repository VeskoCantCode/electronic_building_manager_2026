package org.informatics.dao;

import org.hibernate.Session;

import java.util.List;

public interface GenericDao<T, ID> {
    //CREATE
    void create(Session session, T entity);

    //READ
    T readById(Session session, ID id);
    List<T> readAll(Session session);

    //UPDATE
    void update(Session session, ID id, T entity);

    //DELETE
    void delete(Session session, ID id);

}
