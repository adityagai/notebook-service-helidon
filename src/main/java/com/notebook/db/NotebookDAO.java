package com.notebook.db;

import com.notebook.api.Notebook;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public class NotebookDAO {

    private final EntityManagerFactory emf;

    public NotebookDAO() {
        this.emf = Persistence.createEntityManagerFactory("notebook-pu");
    }

    private <T> T inTransaction(Function<EntityManager, T> work) {
        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T result = work.apply(em);
            tx.commit();
            return result;
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public Optional<Notebook> findById(Long id) {
        return inTransaction(em -> Optional.ofNullable(em.find(Notebook.class, id)));
    }

    public List<Notebook> findAll() {
        return inTransaction(em ->
                em.createNamedQuery("Notebook.findAll", Notebook.class).getResultList());
    }

    public Notebook create(Notebook notebook) {
        return inTransaction(em -> {
            em.persist(notebook);
            em.flush();
            return notebook;
        });
    }

    public Notebook update(Notebook notebook) {
        return inTransaction(em -> em.merge(notebook));
    }

    public void delete(Notebook notebook) {
        inTransaction(em -> {
            Notebook managed = em.find(Notebook.class, notebook.getId());
            if (managed != null) {
                em.remove(managed);
            }
            return null;
        });
    }

    public boolean isHealthy() {
        try {
            return inTransaction(em -> {
                em.createNativeQuery("SELECT 1", Integer.class).getSingleResult();
                return true;
            });
        } catch (Exception e) {
            return false;
        }
    }

    public void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }
}
