package org.informatics.dao;

import org.hibernate.Session;
import org.informatics.data.MonthlyPayment;

import java.util.List;

public class MonthlyPaymentDao extends GenericDaoImpl<MonthlyPayment, Long> {
    public MonthlyPaymentDao(Class<MonthlyPayment> entityClass) {
        super(entityClass);
    }

    @Override
    public void create(Session session, MonthlyPayment monthlyPayment) {
        super.create(session, monthlyPayment);
    }

    @Override
    public MonthlyPayment readById(Session session, Long id) {
        return super.readById(session, id);
    }

    @Override
    public List<MonthlyPayment> readAll(Session session) {
        return super.readAll(session);
    }

    @Override
    public void update(Session session, Long id, MonthlyPayment monthlyPayment) {
        super.update(session, id, monthlyPayment);
    }

    @Override
    public void delete(Session session, Long id) {
        super.delete(session, id);
    }

    @Override
    protected void updateFields(MonthlyPayment existingPayment, MonthlyPayment newPayment) {
        existingPayment.setChargeMonth(newPayment.getChargeMonth());
        existingPayment.setTotalAmount(newPayment.getTotalAmount());
        existingPayment.setPaymentDate(newPayment.getPaymentDate());
        existingPayment.setPaymentMethod(newPayment.getPaymentMethod());
    }
}
