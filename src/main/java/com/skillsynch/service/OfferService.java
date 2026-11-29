package com.skillsynch.service;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.skillsynch.model.Application;
import com.skillsynch.model.ApplicationStatus;
import com.skillsynch.model.Company;
import com.skillsynch.model.Offer;
import com.skillsynch.model.OfferStatus;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.Student;
import com.skillsynch.model.User;
import com.skillsynch.repository.ApplicationRepository;
import com.skillsynch.repository.CompanyRepository;
import com.skillsynch.repository.OfferRepository;
import com.skillsynch.repository.OpportunityRepository;
import com.skillsynch.repository.StudentRepository;
import com.skillsynch.repository.UserRepository;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OfferService {

    /** A candidate with status SELECTED who can still receive an offer. */
    public record SelectedCandidate(Application application, String studentName, String title) {
    }

    public record CompanyOfferRow(Offer offer, String studentName, String studentEmail, String title) {
    }

    public record StudentOfferRow(Offer offer, String companyName, String title) {
    }

    private final OfferRepository offerRepository = new OfferRepository();
    private final ApplicationRepository applicationRepository = new ApplicationRepository();
    private final StudentRepository studentRepository = new StudentRepository();
    private final OpportunityRepository opportunityRepository = new OpportunityRepository();
    private final CompanyRepository companyRepository = new CompanyRepository();
    private final UserRepository userRepository = new UserRepository();

    // ---------------- company side ----------------

    public List<SelectedCandidate> listSelectedCandidates(ObjectId companyUserId) {
        Company company = requireCompany(companyUserId);

        List<SelectedCandidate> rows = new ArrayList<>();
        for (Opportunity o : opportunityRepository.findByCompanyId(company.getId())) {
            for (Application a : applicationRepository.findByOpportunityId(o.getId())) {
                if (a.getStatus() == ApplicationStatus.SELECTED) {
                    String name = studentRepository.findById(a.getStudentId())
                            .map(Student::getName).orElse("Unknown student");
                    rows.add(new SelectedCandidate(a, name, o.getTitle()));
                }
            }
        }
        return rows;
    }

    public Offer createOffer(ObjectId companyUserId, ObjectId applicationId, LocalDate joiningDate) {
        if (applicationId == null || joiningDate == null) {
            throw new IllegalArgumentException("Please select a candidate and a joining date");
        }
        if (!joiningDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Joining date must be in the future");
        }

        Company company = requireCompany(companyUserId);
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));
        Opportunity opp = opportunityRepository.findById(app.getOpportunityId())
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found"));

        if (!company.getId().equals(opp.getCompanyId())) {
            throw new IllegalArgumentException("This is not your opportunity");
        }
        if (app.getStatus() != ApplicationStatus.SELECTED) {
            throw new IllegalArgumentException("Only selected candidates can receive an offer");
        }
        if (offerRepository.countActiveForOpportunity(opp.getId()) >= opp.getPositions()) {
            throw new IllegalArgumentException("All " + opp.getPositions()
                    + " position(s) of this opportunity already have offers");
        }

        Offer offer = new Offer();
        offer.setApplicationId(app.getId());
        offer.setStudentId(app.getStudentId());
        offer.setOpportunityId(app.getOpportunityId());
        offer.setJoiningDate(joiningDate);

        try {
            offerRepository.insert(offer);
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY) {
                throw new IllegalArgumentException("An offer was already made to this candidate");
            }
            throw e;
        }

        try {
            applicationRepository.updateStatus(app.getId(), ApplicationStatus.OFFER_EXTENDED);
        } catch (RuntimeException e) {
            offerRepository.delete(offer.getId()); // undo, so the data stays consistent
            throw e;
        }
        return offer;
    }

    public List<CompanyOfferRow> listCompanyOffers(ObjectId companyUserId) {
        Company company = requireCompany(companyUserId);

        Map<ObjectId, Opportunity> opportunities = new HashMap<>();
        for (Opportunity o : opportunityRepository.findByCompanyId(company.getId())) {
            opportunities.put(o.getId(), o);
        }

        List<CompanyOfferRow> rows = new ArrayList<>();
        for (Offer offer : offerRepository.findByOpportunityIds(opportunities.keySet())) {
            Student student = studentRepository.findById(offer.getStudentId()).orElse(null);
            String name = student == null ? "Unknown student" : student.getName();
            String email = student == null ? "" : userRepository.findById(student.getUserId())
                    .map(User::getEmail).orElse("");
            rows.add(new CompanyOfferRow(offer, name, email, opportunities.get(offer.getOpportunityId()).getTitle()));
        }
        rows.sort((a, b) -> b.offer().getCreatedAt().compareTo(a.offer().getCreatedAt())); // newest first
        return rows;
    }

    // ---------------- student side ----------------

    public List<StudentOfferRow> listStudentOffers(ObjectId studentUserId) {
        List<StudentOfferRow> rows = new ArrayList<>();
        Student student = studentRepository.findByUserId(studentUserId).orElse(null);
        if (student == null) {
            return rows;
        }

        for (Offer offer : offerRepository.findByStudentId(student.getId())) {
            Opportunity opp = opportunityRepository.findById(offer.getOpportunityId()).orElse(null);
            if (opp == null) {
                continue;
            }
            String company = companyRepository.findById(opp.getCompanyId())
                    .map(Company::getName).orElse("Unknown company");
            rows.add(new StudentOfferRow(offer, company, opp.getTitle()));
        }
        rows.sort((a, b) -> b.offer().getCreatedAt().compareTo(a.offer().getCreatedAt()));
        return rows;
    }

    /** The student accepts or rejects. Works only once, while the offer is still PENDING. */
    public void respond(ObjectId studentUserId, ObjectId offerId, boolean accept) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new IllegalArgumentException("Create your profile first"));
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new IllegalArgumentException("Offer not found"));

        if (!student.getId().equals(offer.getStudentId())) {
            throw new IllegalArgumentException("This offer is not yours");
        }

        OfferStatus newStatus = accept ? OfferStatus.ACCEPTED : OfferStatus.REJECTED;
        if (!offerRepository.updateStatusIfPending(offerId, newStatus)) {
            throw new IllegalArgumentException("This offer has already been answered");
        }
        applicationRepository.updateStatus(offer.getApplicationId(),
                accept ? ApplicationStatus.OFFER_ACCEPTED : ApplicationStatus.OFFER_REJECTED);
    }

    private Company requireCompany(ObjectId companyUserId) {
        return companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new IllegalArgumentException("Create your company profile first"));
    }
}
