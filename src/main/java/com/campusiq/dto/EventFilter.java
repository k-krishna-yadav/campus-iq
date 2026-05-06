package com.campusiq.dto;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class EventFilter {

    private String q;
    private String category;
    private String department;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    private String mode;

    public String getQ() {
        return q;
    }

    public void setQ(String q) {
        this.q = q;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public boolean hasActiveFilters() {
        return hasText(q) || hasText(category) || hasText(department) || date != null || hasText(mode);
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
