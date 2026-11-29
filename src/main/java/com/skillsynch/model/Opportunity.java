package com.skillsynch.model;

import org.bson.types.ObjectId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Opportunity {

    private ObjectId id;
    private ObjectId companyId;
    private String title;
    private String description;
    private OpportunityType type;
    private int positions = 1;
    private double minCgpa;
    private List<String> allowedBranches = new ArrayList<>();
    private List<RequiredSkill> requiredSkills = new ArrayList<>();
    private LocalDate deadline;
    private OpportunityStatus status = OpportunityStatus.PENDING;
    private Instant createdAt = Instant.now();

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }
    public ObjectId getCompanyId() { return companyId; }
    public void setCompanyId(ObjectId companyId) { this.companyId = companyId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public OpportunityType getType() { return type; }
    public void setType(OpportunityType type) { this.type = type; }
    public int getPositions() { return positions; }
    public void setPositions(int positions) { this.positions = positions; }
    public double getMinCgpa() { return minCgpa; }
    public void setMinCgpa(double minCgpa) { this.minCgpa = minCgpa; }
    public List<String> getAllowedBranches() { return allowedBranches; }
    public void setAllowedBranches(List<String> allowedBranches) { this.allowedBranches = allowedBranches; }
    public List<RequiredSkill> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(List<RequiredSkill> requiredSkills) { this.requiredSkills = requiredSkills; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public OpportunityStatus getStatus() { return status; }
    public void setStatus(OpportunityStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
