package org.example.previcontrol.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;
import org.example.previcontrol.model.Advogado;

public class AdvogadoDAO {

    public void salvar(Advogado advogado) {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(advogado);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public Advogado atualizar(Advogado advogado) {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Advogado atualizado = em.merge(advogado);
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
            Advogado a = em.find(Advogado.class, id);
            if (a != null) em.remove(a);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public Advogado buscarPorId(Long id) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.find(Advogado.class, id);
        } finally {
            em.close();
        }
    }

    public List<Advogado> listarTodos() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery("SELECT a FROM Advogado a ORDER BY a.nome", Advogado.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public Advogado buscarOuCriarPerfilUnico() {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            List<Advogado> lista = em.createQuery("SELECT a FROM Advogado a ORDER BY a.id ASC", Advogado.class)
                    .setMaxResults(1)
                    .getResultList();

            if (!lista.isEmpty()) {
                return lista.get(0);
            }

            Advogado padrao = new Advogado();
            padrao.setNome("Advogado Responsável");
            padrao.setOab("000000");
            padrao.setCpf("00000000000");
            padrao.setTelefone("");

            tx.begin();
            em.persist(padrao);
            tx.commit();
            return padrao;
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }
}