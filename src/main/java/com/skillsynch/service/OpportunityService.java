package com.skillsynch.service;

import com.skillsynch.model.Company;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.OpportunityStatus;
import com.skillsynch.model.OpportunityType;
import com.skillsynch.model.RequiredSkill;
import com.skillsynch.repository.CompanyRepository;
import com.skillsynch.repository.OpportunityRepository;
import com.skillsynch.repository.SkillRepository;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class OpportunityService {

    private static final int MAX_POSITIONS = 500;

    private final OpportunityRepository opportunityRepository = new OpportunityRepository();
    private final CompanyRepository companyRepository = new CompanyRepository();
    private final SkillRepository skillRepository = new SkillRepository();

    /** One position. Kept so that older code and tests still work. */
    public Opportunity post(ObjectId userId, String title, String description,
                            OpportunityType type, double minCgpa,
                            List<String> allowedBranches,
                            List<RequiredSkill> requiredSkills, LocalDate deadline) {
        return post(userId, title, description, type, minCgpa, allowedBranches, requiredSkills, deadline, 1);
    }

    /** The new posting is saved as PENDING. Students see it only after an admin approves it. */
    public Opportunity post(ObjectId userId, String title, String description,
                            OpportunityType type, double minCgpa,
                            List<String> allowedBranches,
                            List<RequiredSkill> requiredSkills, LocalDate deadline,
                            int positions) {

        Company company = companyRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Create your company profile first"));
        if (!company.isApproved()) {
            throw new IllegalArgumentException("Your company is not approved by admin yet");
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
        if (type == null) {
            throw new IllegalArgumentException("Type (INTERNSHIP or JOB) is required");
        }
        if (positions < 1 || positions > MAX_POSITIONS) {
            throw new IllegalArgumentException("Positions must be between 1 and " + MAX_POSITIONS);
        }
        if (minCgpa < 0 || minCgpa > 10) {
            throw new IllegalArgumentException("Minimum CGPA must be between 0 and 10");
        }
        if (deadline != null && deadline.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Deadline cannot be in the past");
        }
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            throw new IllegalArgumentException("Add at least one required skill");
        }

        List<RequiredSkill> cleaned = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (RequiredSkill r : requiredSkills) {
            String key = r.name() == null ? "" : r.name().trim().toLowerCase().replaceAll("\\s+", " ");
            if (!skillRepository.exists(key)) {
                throw new IllegalArgumentException("'" + r.name() + "' is not in the skill list");
            }
            if (!seen.add(key)) {
                throw new IllegalArgumentException("Skill '" + key + "' is added twice");
            }
            if (r.minLevel() < 1 || r.minLevel() > 5) {
                throw new IllegalArgumentException("Required level must be between 1 and 5");
            }
            if (r.weight() < 1 || r.weight() > 5) {
                throw new IllegalArgumentException("Skill weight must be between 1 and 5");
            }
            cleaned.add(new RequiredSkill(key, r.minLevel(), r.weight(), r.mandatory()));
        }

        List<String> branches = new ArrayList<>();
        if (allowedBranches != null) {
            for (String b : allowedBranches) {
                if (b != null && !b.isBlank()) {
                    branches.add(b.trim().toUpperCase());
                }
            }
        }

        Opportunity o = new Opportunity();
        o.setCompanyId(company.getId());
        o.setTitle(title.trim());
        o.setDescription(description == null ? "" : description.trim());
        o.setType(type);
        o.setPositions(positions);
        o.setMinCgpa(minCgpa);
        o.setAllowedBranches(branches);   // empty list = all branches allowed
        o.setRequiredSkills(cleaned);
        o.setDeadline(deadline);
        o.setStatus(OpportunityStatus.PENDING);
        return opportunityRepository.insert(o);
    }

    /** All opportunities a student can currently see: OPEN (approved) and deadline not passed. */
    public List<Opportunity> listOpen() {
        List<Opportunity> result = new ArrayList<>();
        for (Opportunity o : opportunityRepository.findByStatus(OpportunityStatus.OPEN)) {
            if (o.getDeadline() == null || !o.getDeadline().isBefore(LocalDate.now())) {
                result.add(o);
            }
        }
        return result;
    }

    public List<Opportunity> listByCompany(ObjectId userId) {
        return companyRepository.findByUserId(userId)
                .map(c -> opportunityRepository.findByCompanyId(c.getId()))
                .orElse(new ArrayList<>());
    }

    /** Only the company that posted it can close it. */
    public void close(ObjectId userId, ObjectId opportunityId) {
        Company company = companyRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Create your company profile first"));
        Opportunity o = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found"));

        if (!company.getId().equals(o.getCompanyId())) {
            throw new IllegalArgumentException("You can only close your own opportunities");
        }
        opportunityRepository.updateStatus(opportunityId, OpportunityStatus.CLOSED);
    }
}