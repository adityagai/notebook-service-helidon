package com.notebook.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.notebook.core.NotebookStatus;

import java.time.Instant;

public class Notebook {

    @JsonProperty
    private Long id;

    @JsonProperty
    private String title;

    @JsonProperty
    private String description;

    @JsonProperty
    private NotebookStatus status;

    @JsonProperty
    private Instant createdAt;

    @JsonProperty
    private Instant updatedAt;

    public Notebook() {
    }

    public Notebook(String title, String description) {
        this.title = title;
        this.description = description;
        this.status = NotebookStatus.ACTIVE;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public NotebookStatus getStatus() { return status; }
    public void setStatus(NotebookStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
