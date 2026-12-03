package org.example.previcontrol.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;
import org.example.previcontrol.model.Pagamento;

public class PagamentoDAO {

    public void salvar(Pagamento pagamento) {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(pagamento);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public Pagamento atualizar(Pagamento pagamento) {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Pagamento atualizado = em.merge(pagamento);
            tx.commit();
            return atualizado;
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void remover(Long id) {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Pagamento pg = em.find(Pagamento.class, id);
            if (pg != null) em.remove(pg);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public Pagamento buscarPorId(Long id) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.find(Pagamento.class, id);
        } finally {
            em.close();
        }
    }

    public List<Pagamento> listarTodos() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT pg FROM Pagamento pg ORDER BY pg.dataVencimento ASC",
                    Pagamento.class
            ).getResultList();
        } finally {
            em.close();
        }
    }


    public List<Pagamento> listarComPedido() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT pg FROM Pagamento pg " +
                            "JOIN FETCH pg.pedido ped " +
                            "JOIN FETCH ped.cliente " +
                            "ORDER BY pg.dataVencimento ASC",
                    Pagamento.class
            ).getResultList();
        } finally {
            em.close();
        }
    }

    // CONSULTA JPQL 2 (Relatório): Pagamentos por status + soma total
    public List<Pagamento> relatorioPorStatus(org.example.previcontrol.model.enums.StatusPagamento status) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT pg FROM Pagamento pg " +
                            "JOIN FETCH pg.pedido ped " +
                            "JOIN FETCH ped.cliente " +
                            "WHERE pg.status = :status " +
                            "ORDER BY pg.dataVencimento ASC",
                    Pagamento.class
            ).setParameter("status", status).getResultList();
        } finally {
            em.close();
        }
    }
}