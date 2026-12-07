package org.example.previcontrol.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.time.LocalDate;
import java.util.List;
import org.example.previcontrol.model.Pagamento;
import org.example.previcontrol.model.enums.StatusPagamento;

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

    public void atualizarAtrasosPendentes() {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.createQuery(
                            "UPDATE Pagamento pg SET pg.status = :atrasado " +
                                    "WHERE pg.status = :pendente " +
                                    "AND pg.dataVencimento IS NOT NULL " +
                                    "AND pg.dataVencimento < :hoje"
                    )
                    .setParameter("atrasado", StatusPagamento.ATRASADO)
                    .setParameter("pendente", StatusPagamento.PENDENTE)
                    .setParameter("hoje", LocalDate.now())
                    .executeUpdate();
            tx.commit();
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
                            "ORDER BY pg.dataVencimento ASC, pg.id ASC",
                    Pagamento.class
            ).getResultList();
        } finally {
            em.close();
        }
    }

    public List<Pagamento> relatorioPorStatus(StatusPagamento status) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT pg FROM Pagamento pg " +
                            "JOIN FETCH pg.pedido ped " +
                            "JOIN FETCH ped.cliente " +
                            "WHERE pg.status = :status " +
                            "ORDER BY pg.dataVencimento ASC, pg.id ASC",
                    Pagamento.class
            ).setParameter("status", status).getResultList();
        } finally {
            em.close();
        }
    }

    public List<Pagamento> listarRecebimentosPorPeriodoECliente(
            LocalDate inicio,
            LocalDate fim,
            Long clienteId
    ) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder(
                    "SELECT pg FROM Pagamento pg " +
                            "JOIN FETCH pg.pedido ped " +
                            "JOIN FETCH ped.cliente cli " +
                            "WHERE pg.status = :pago "
            );
            if (inicio != null) {
                jpql.append("AND pg.dataPagamento >= :inicio ");
            }
            if (fim != null) {
                jpql.append("AND pg.dataPagamento <= :fim ");
            }
            if (clienteId != null) {
                jpql.append("AND cli.id = :clienteId ");
            }
            jpql.append("ORDER BY pg.dataPagamento ASC, pg.id ASC");

            var query = em.createQuery(jpql.toString(), Pagamento.class)
                    .setParameter("pago", StatusPagamento.PAGO);
            if (inicio != null) {
                query.setParameter("inicio", inicio);
            }
            if (fim != null) {
                query.setParameter("fim", fim);
            }
            if (clienteId != null) {
                query.setParameter("clienteId", clienteId);
            }
            return query.getResultList();
        } finally {
            em.close();
        }
    }
}