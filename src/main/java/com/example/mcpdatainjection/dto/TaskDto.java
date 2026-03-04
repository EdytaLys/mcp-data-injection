package com.example.mcpdatainjection.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

/**
 * Data Transfer Object representing a task as accepted by the mcp-tasks tool.
 * All fields except title and status are optional.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class TaskDto {

    /** Short summary of the task (required). */
    private String title;

    /** Detailed description of the task (optional). */
    private String description;

    /**
     * Current status (required).
     * Allowed values: TODO, IN_PROGRESS, DONE, CANCELLED, ON_HOLD
     */
    private String status;

    /** Due date in YYYY-MM-DD format (optional). */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dueDate;

    // --- Getters & Setters ---

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
}
