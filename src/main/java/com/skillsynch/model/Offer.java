package com.skillsynch.model;

import org.bson.types.ObjectId;

import java.time.Instant;
import java.time.LocalDate;

public class Offer {

    private ObjectId id;
    private ObjectId applicationId;
    private ObjectId studentId;
    private ObjectId opportunityId;
    private LocalDate joiningDate;
    private OfferStatus status = OfferStatus.PENDING;
    private Instant createdAt = Instant.now();

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }
    public ObjectId getApplicationId() { return applicationId; }
    public void setApplicationId(ObjectId applicationId) { this.applicationId = applicationId; }
    public ObjectId getStudentId() { return studentId; }
    public void setStudentId(ObjectId studentId) { this.studentId = studentId; }
    public ObjectId getOpportunityId() { return opportunityId; }
    public void setOpportunityId(ObjectId opportunityId) { this.opportunityId = opportunityId; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }
    public OfferStatus getStatus() { return status; }
    public void setStatus(OfferStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}