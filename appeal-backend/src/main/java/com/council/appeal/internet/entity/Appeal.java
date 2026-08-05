package com.council.appeal.internet.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Appeal entity for internet_db (public-facing).
 * Raw appeals exactly as submitted by customers. No workflow state lives here.
 */
@Entity
@Table(name = "appeals")
public class Appeal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Customer name is required")
    @Column(nullable = false)
    private String customerName;

    @NotBlank(message = "Subject is required")
    @Column(nullable = false)
    private String subject;

    @NotBlank(message = "Message is required")
    @Column(nullable = false, length = 2000)
    private String message;

    @NotNull(message = "Submitted timestamp is required")
    @Column(nullable = false)
    private LocalDateTime submittedAt;

    public Appeal() {
    }

    @PrePersist
    protected void onCreate() {
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final Appeal a = new Appeal();

        public Builder id(Long id) {
            a.id = id;
            return this;
        }

        public Builder customerName(String customerName) {
            a.customerName = customerName;
            return this;
        }

        public Builder subject(String subject) {
            a.subject = subject;
            return this;
        }

        public Builder message(String message) {
            a.message = message;
            return this;
        }

        public Builder submittedAt(LocalDateTime submittedAt) {
            a.submittedAt = submittedAt;
            return this;
        }

        public Appeal build() {
            return a;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }
}
