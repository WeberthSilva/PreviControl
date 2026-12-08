package org.example.previcontrol.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;
import org.example.previcontrol.model.PedidoAposentadoria;

public class PedidoDAO {

    public void salvar(PedidoAposentadoria pedido) {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(pedido);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public PedidoAposentadoria atualizar(PedidoAposentadoria pedido) {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            PedidoAposentadoria atualizado = em.merge(pedido);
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
            PedidoAposentadoria p = em.find(PedidoAposentadoria.class, id);
            if (p != null) em.remove(p);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public PedidoAposentadoria buscarPorId(Long id) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.find(PedidoAposentadoria.class, id);
        } finally {
            em.close();
        }
    }

    public List<PedidoAposentadoria> listarTodos() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT p FROM PedidoAposentadoria p ORDER BY p.dataAbertura DESC",
                    PedidoAposentadoria.class
            ).getResultList();
        } finally {
            em.close();
        }
    }

    public List<PedidoAposentadoria> listarComDetalhes() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT DISTINCT p FROM PedidoAposentadoria p " +
                            "JOIN FETCH p.cliente " +
                            "LEFT JOIN FETCH p.advogado " +
                            "LEFT JOIN FETCH p.documentos " +
                            "ORDER BY p.dataAbertura DESC",
                    PedidoAposentadoria.class
            ).getResultList();
        } finally {
            em.close();
        }
    }

    // CONSULTA JPQL 1 (Relatório): Pedidos por situação
    public List<PedidoAposentadoria> relatorioPorSituacao(org.example.previcontrol.model.enums.SituacaoPedido situacao) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT DISTINCT p FROM PedidoAposentadoria p " +
                            "JOIN FETCH p.cliente " +
                            "LEFT JOIN FETCH p.advogado " +
                            "WHERE p.situacao = :situacao " +
                            "ORDER BY p.dataAbertura DESC",
                    PedidoAposentadoria.class
            ).setParameter("situacao", situacao).getResultList();
        } finally {
            em.close();
        }
    }
    public List<PedidoAposentadoria> listarComDocumentosPendentes() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT DISTINCT p FROM PedidoAposentadoria p "
                            + "LEFT JOIN FETCH p.cliente "
                            + "LEFT JOIN FETCH p.advogado "
                            + "WHERE TRIM(COALESCE(p.documentosPendentes, '')) <> '' "
                            + "ORDER BY p.id DESC",
                    PedidoAposentadoria.class
            ).getResultList();
        } finally {
            em.close();
        }
    }
}