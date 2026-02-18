package com.notebook.db;

import com.notebook.api.Notebook;

import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;

@RequestScoped
public class NotebookDAO {

    @PersistenceContext(unitName = "notebook-pu")
    private EntityManager em;

    public Optional<Notebook> findById(Long id) {
        return Optional.ofNullable(em.find(Notebook.class, id));
    }

    public List<Notebook> findAll() {
        return em.createNamedQuery("Notebook.findAll", Notebook.class).getResultList();
    }

    public Notebook create(Notebook notebook) {
        em.persist(notebook);
        em.flush();
        return notebook;
    }

    public Notebook update(Notebook notebook) {
        return em.merge(notebook);
    }

    public void delete(Notebook notebook) {
        em.remove(em.contains(notebook) ? notebook : em.merge(notebook));
    }
}
