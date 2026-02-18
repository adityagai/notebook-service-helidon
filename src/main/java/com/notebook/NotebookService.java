package com.notebook;

import com.notebook.api.Notebook;
import com.notebook.core.NotebookStatus;
import com.notebook.db.NotebookDAO;
import io.helidon.webserver.Routing;
import io.helidon.webserver.ServerRequest;
import io.helidon.webserver.ServerResponse;
import io.helidon.webserver.Service;

import java.util.Optional;

public class NotebookService implements Service {

    private final NotebookDAO dao;

    public NotebookService(NotebookDAO dao) {
        this.dao = dao;
    }

    @Override
    public void update(Routing.Rules rules) {
        rules
                .get("/", this::listAll)
                .get("/{id}", this::getById)
                .post("/", this::create)
                .put("/{id}", this::updateNotebook)
                .delete("/{id}", this::deleteNotebook)
                .patch("/{id}/archive", this::archive);
    }

    private void listAll(ServerRequest req, ServerResponse res) {
        res.send(dao.findAll());
    }

    private void getById(ServerRequest req, ServerResponse res) {
        long id = Long.parseLong(req.path().param("id"));
        Optional<Notebook> notebook = dao.findById(id);
        if (notebook.isPresent()) {
            res.send(notebook.get());
        } else {
            res.status(404).send();
        }
    }

    private void create(ServerRequest req, ServerResponse res) {
        req.content().as(Notebook.class).thenAccept(notebook -> {
            Notebook created = dao.create(notebook);
            res.status(201).send(created);
        }).exceptionally(ex -> {
            res.status(400).send("{\"error\":\"Invalid request body\"}");
            return null;
        });
    }

    private void updateNotebook(ServerRequest req, ServerResponse res) {
        long id = Long.parseLong(req.path().param("id"));
        Optional<Notebook> existing = dao.findById(id);
        if (existing.isEmpty()) {
            res.status(404).send();
            return;
        }
        req.content().as(Notebook.class).thenAccept(input -> {
            Notebook notebook = existing.get();
            if (input.getTitle() != null) notebook.setTitle(input.getTitle());
            if (input.getDescription() != null) notebook.setDescription(input.getDescription());
            if (input.getStatus() != null) notebook.setStatus(input.getStatus());
            Notebook updated = dao.update(notebook);
            res.send(updated);
        }).exceptionally(ex -> {
            res.status(400).send("{\"error\":\"Invalid request body\"}");
            return null;
        });
    }

    private void deleteNotebook(ServerRequest req, ServerResponse res) {
        long id = Long.parseLong(req.path().param("id"));
        Optional<Notebook> existing = dao.findById(id);
        if (existing.isEmpty()) {
            res.status(404).send();
            return;
        }
        dao.delete(existing.get());
        res.status(204).send();
    }

    private void archive(ServerRequest req, ServerResponse res) {
        long id = Long.parseLong(req.path().param("id"));
        Optional<Notebook> existing = dao.findById(id);
        if (existing.isEmpty()) {
            res.status(404).send();
            return;
        }
        Notebook notebook = existing.get();
        notebook.setStatus(NotebookStatus.ARCHIVED);
        Notebook updated = dao.update(notebook);
        res.send(updated);
    }
}
