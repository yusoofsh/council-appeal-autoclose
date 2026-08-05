package com.council.appeal.intranet.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * IntranetAppeal entity for intranet_db (staff workflow).
 * Holds workflow state, officer response, and closure metadata.
 * Linked to the customer's original appeal by sharing its id.
 */
@Entity
@Table(name = "intranet_appeals")
public class IntranetAppeal {

    /** Same id as the originating Appeal in internet_db. Not generated. */
    @Id
    private Long id;

    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false, length = 2000)
    private String message;

    @Column(nullable = false)
    private LocalDateTime submittedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppealStatus status;

    @Column(length = 2000)
    private String officerResponse;

    private LocalDateTime respondedAt;

    private LocalDateTime closedAt;

    private String closeReason;

    private LocalDateTime lastUpdated;

    public IntranetAppeal() {
    }

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
    }

    public enum AppealStatus {
        OPEN,
        AWAITING_CUSTOMER,
        CLOSED
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final IntranetAppeal a = new IntranetAppeal();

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

        public Builder status(AppealStatus status) {
            a.status = status;
            return this;
        }

        public Builder officerResponse(String officerResponse) {
            a.officerResponse = officerResponse;
            return this;
        }

        public Builder respondedAt(LocalDateTime respondedAt) {
            a.respondedAt = respondedAt;
            return this;
        }

        public Builder closedAt(LocalDateTime closedAt) {
            a.closedAt = closedAt;
            return this;
        }

        public Builder closeReason(String closeReason) {
            a.closeReason = closeReason;
            return this;
        }

        public IntranetAppeal build() {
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

    public AppealStatus getStatus() {
        return status;
    }

    public void setStatus(AppealStatus status) {
        this.status = status;
    }

    public String getOfficerResponse() {
        return officerResponse;
    }

    public void setOfficerResponse(String officerResponse) {
        this.officerResponse = officerResponse;
    }

    public LocalDateTime getRespondedAt() {
        return respondedAt;
    }

    public void setRespondedAt(LocalDateTime respondedAt) {
        this.respondedAt = respondedAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public String getCloseReason() {
        return closeReason;
    }

    public void setCloseReason(String closeReason) {
        this.closeReason = closeReason;
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
