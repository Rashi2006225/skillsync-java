package com.skillsynch.service;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.ApplicationStatus;
import com.skillsynch.model.Company;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.OpportunityStatus;
import com.skillsynch.model.Role;
import com.skillsynch.model.User;
import com.skillsynch.repository.CompanyRepository;
import com.skillsynch.repository.OpportunityRepository;
import com.skillsynch.repository.UserRepository;
import org.bson.types.ObjectId;
import com.skillsynch.model.OfferStatus;

import java.util.ArrayList;
import java.util.List;

public class AdminService {

    /** Counts shown on the admin overview. */
    public record Stats(long students, long companies, long pendingCompanies,
                        long opportunities, long openOpportunities,
                        long applications, long offersAccepted) {
    }

    /** A company waiting for approval, with its contact email. */
    public record PendingCompany(Company company, String email) {
    }

    /** A posting waiting for approval, with the name of the company that posted it. */
    public record PendingOpportunity(Opportunity opportunity, String companyName) {
    }

    private final UserRepository userRepository = new UserRepository();
    private final CompanyRepository companyRepository = new CompanyRepository();
    private final OpportunityRepository opportunityRepository = new OpportunityRepository();

    public Stats getStats(ObjectId adminUserId) {
        requireAdmin(adminUserId);

        MongoDatabase db = MongoConfig.getDatabase();
        return new Stats(
                db.getCollection("users").countDocuments(Filters.eq("role", Role.STUDENT.name())),
                db.getCollection("companies").countDocuments(),
                db.getCollection("companies").countDocuments(Filters.eq("approved", false)),
                db.getCollection("opportunities").countDocuments(),
                db.getCollection("opportunities").countDocuments(
                        Filters.eq("status", OpportunityStatus.OPEN.name())),
                db.getCollection("applications").countDocuments(),
                db.getCollection("offers").countDocuments(
                        Filters.eq("status",OfferStatus.ACCEPTED.name())));
    }

    // ---------------- companies ----------------

    public List<PendingCompany> listPendingCompanies(ObjectId adminUserId) {
        requireAdmin(adminUserId);

        List<PendingCompany> rows = new ArrayList<>();
        for (Company c : companyRepository.findPending()) {
            String email = userRepository.findById(c.getUserId())
                    .map(User::getEmail).orElse("unknown");
            rows.add(new PendingCompany(c, email));
        }
        return rows;
    }

    public void approveCompany(ObjectId adminUserId, ObjectId companyId) {
        requireAdmin(adminUserId);

        companyRepository.findById(companyId)
                .orElseThrow(() -> new IllegalArgumentException("Company not found"));
        companyRepository.setApproved(companyId, true);
    }

    // ---------------- postings ----------------

    /** Postings waiting for a decision, oldest first. */
    public List<PendingOpportunity> listPendingOpportunities(ObjectId adminUserId) {
        requireAdmin(adminUserId);

        List<PendingOpportunity> rows = new ArrayList<>();
        for (Opportunity o : opportunityRepository.findByStatus(OpportunityStatus.PENDING)) {
            String company = companyRepository.findById(o.getCompanyId())
                    .map(Company::getName).orElse("Unknown company");
            rows.add(new PendingOpportunity(o, company));
        }
        rows.sort((a, b) -> a.opportunity().getCreatedAt().compareTo(b.opportunity().getCreatedAt()));
        return rows;
    }

    public void approveOpportunity(ObjectId adminUserId, ObjectId opportunityId) {
        decide(adminUserId, opportunityId, OpportunityStatus.OPEN);
    }

    public void rejectOpportunity(ObjectId adminUserId, ObjectId opportunityId) {
        decide(adminUserId, opportunityId, OpportunityStatus.REJECTED);
    }

    private void decide(ObjectId adminUserId, ObjectId opportunityId, OpportunityStatus newStatus) {
        requireAdmin(adminUserId);

        Opportunity o = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found"));
        if (o.getStatus() != OpportunityStatus.PENDING) {
            throw new IllegalArgumentException("This posting has already been reviewed");
        }
        opportunityRepository.updateStatus(opportunityId, newStatus);
    }

    private void requireAdmin(ObjectId userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Admin access required"));
        if (user.getRole() != Role.ADMIN || !user.isActive()) {
            throw new IllegalArgumentException("Admin access required");
        }
    }
}