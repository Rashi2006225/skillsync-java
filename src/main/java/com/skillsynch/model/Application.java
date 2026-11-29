package com.skillsynch.model;

import java.time.Instant;
import org.bson.types.ObjectId;

public class Application {

    private ObjectId id;
    private ObjectId studentId;
    private ObjectId opportunityId;
    private double matchScore;
    private ApplicationStatus status = ApplicationStatus.APPLIED;
    private Instant appliedAt = Instant.now();

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }

    public ObjectId getStudentId() { return studentId; }
    public void setStudentId(ObjectId studentId) { this.studentId = studentId; }

    public ObjectId getOpportunityId() { return opportunityId; }
    public void setOpportunityId(ObjectId opportunityId) { this.opportunityId = opportunityId; }

    public double getMatchScore() { return matchScore; }
    public void setMatchScore(double matchScore) { this.matchScore = matchScore; }

    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }

    public Instant getAppliedAt() { return appliedAt; }
    public void setAppliedAt(Instant appliedAt) { this.appliedAt = appliedAt; }
}