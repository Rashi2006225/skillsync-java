package com.skillsynch.service;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.skillsynch.model.Application;
import com.skillsynch.model.ApplicationStatus;
import com.skillsynch.model.Company;
import com.skillsynch.model.MatchResult;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.OpportunityStatus;
import com.skillsynch.model.Student;
import com.skillsynch.repository.ApplicationRepository;
import com.skillsynch.repository.CompanyRepository;
import com.skillsynch.repository.OpportunityRepository;
import com.skillsynch.repository.StudentRepository;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ApplicationService {

    /** One row of the company's applicant list. */
    public record Applicant(Application application, Student student) {
    }

    /** One opportunity as a student sees it. */
    public record OpportunityCard(Opportunity opportunity, String companyName,
                                  MatchResult result, boolean applied) {
    }

    /** One row of "My applications". */
    public record MyApplication(Application application, String title, String companyName) {
    }

    /** One row of the company's "Shortlisted" list. */
    public record ShortlistedRow(Application application, Student student, Opportunity opportunity) {
    }

    private final ApplicationRepository applicationRepository = new ApplicationRepository();
    private final StudentRepository studentRepository = new StudentRepository();
    private final OpportunityRepository opportunityRepository = new OpportunityRepository();
    private final CompanyRepository companyRepository = new CompanyRepository();
    private final MatchingService matchingService = new MatchingService();

    /** Student applies. The match score at this moment is saved with the application. */
    public Application apply(ObjectId studentUserId, ObjectId opportunityId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new IllegalArgumentException("Create your profile first"));
        Opportunity opp = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found"));

        if (opp.getStatus() != OpportunityStatus.OPEN) {
            throw new IllegalArgumentException("This opportunity is closed");
        }
        if (opp.getDeadline() != null && opp.getDeadline().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("The deadline has passed");
        }

        MatchResult result = matchingService.match(student, opp);
        if (!result.eligible()) {
            throw new IllegalArgumentException(
                    "You are not eligible: " + String.join("; ", result.blockers()));
        }
        if (applicationRepository.exists(student.getId(), opp.getId())) {
            throw new IllegalArgumentException("You have already applied");
        }

        Application app = new Application();
        app.setStudentId(student.getId());
        app.setOpportunityId(opp.getId());
        app.setMatchScore(result.score());

        try {
            return applicationRepository.insert(app);
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY) {
                throw new IllegalArgumentException("You have already applied");
            }
            throw e;
        }
    }

    public List<Application> listMyApplications(ObjectId studentUserId) {
        return studentRepository.findByUserId(studentUserId)
                .map(s -> applicationRepository.findByStudentId(s.getId()))
                .orElse(new ArrayList<>());
    }

    /** Open opportunities with this student's match score, best first. */
    public List<OpportunityCard> browseOpportunities(ObjectId studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new IllegalArgumentException("Create your profile first"));

        List<Opportunity> open = new ArrayList<>();
        for (Opportunity o : opportunityRepository.findByStatus(OpportunityStatus.OPEN)) {
            if (o.getDeadline() == null || !o.getDeadline().isBefore(LocalDate.now())) {
                open.add(o);
            }
        }

        List<OpportunityCard> cards = new ArrayList<>();
        for (MatchingService.Recommendation r : matchingService.rankOpportunities(student, open)) {
            Opportunity o = r.opportunity();
            String company = companyRepository.findById(o.getCompanyId())
                    .map(Company::getName).orElse("Unknown company");
            boolean applied = applicationRepository.exists(student.getId(), o.getId());
            cards.add(new OpportunityCard(o, company, r.result(), applied));
        }
        return cards;
    }

    public List<MyApplication> listMyApplicationDetails(ObjectId studentUserId) {
        List<MyApplication> rows = new ArrayList<>();
        for (Application a : listMyApplications(studentUserId)) {
            Opportunity o = opportunityRepository.findById(a.getOpportunityId()).orElse(null);
            if (o == null) {
                continue;
            }
            String company = companyRepository.findById(o.getCompanyId())
                    .map(Company::getName).orElse("Unknown company");
            rows.add(new MyApplication(a, o.getTitle(), company));
        }
        return rows;
    }

    /** Candidates of all this company's opportunities who are SHORTLISTED, in INTERVIEW or SELECTED. */
    public List<ShortlistedRow> listShortlisted(ObjectId companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new IllegalArgumentException("Create your company profile first"));

        List<ShortlistedRow> rows = new ArrayList<>();
        for (Opportunity o : opportunityRepository.findByCompanyId(company.getId())) {
            for (Application a : applicationRepository.findByOpportunityId(o.getId())) {
                ApplicationStatus s = a.getStatus();
                if (s == ApplicationStatus.SHORTLISTED || s == ApplicationStatus.INTERVIEW
                        || s == ApplicationStatus.SELECTED) {
                    studentRepository.findById(a.getStudentId())
                            .ifPresent(student -> rows.add(new ShortlistedRow(a, student, o)));
                }
            }
        }
        rows.sort((x, y) -> Double.compare(
                y.application().getMatchScore(), x.application().getMatchScore()));
        return rows;
    }

    /** Company sees everyone who applied to its opportunity, highest match score first. */
    public List<Applicant> listApplicants(ObjectId companyUserId, ObjectId opportunityId) {
        requireOwnedOpportunity(companyUserId, opportunityId);

        List<Applicant> result = new ArrayList<>();
        for (Application a : applicationRepository.findByOpportunityId(opportunityId)) {
            studentRepository.findById(a.getStudentId())
                    .ifPresent(s -> result.add(new Applicant(a, s)));
        }
        result.sort((x, y) -> Double.compare(
                y.application().getMatchScore(), x.application().getMatchScore()));
        return result;
    }

    /** Company shortlists, interviews, selects or rejects. Only valid status changes are allowed. */
    public void updateStatus(ObjectId companyUserId, ObjectId applicationId, ApplicationStatus newStatus) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));
        requireOwnedOpportunity(companyUserId, app.getOpportunityId());

        if (!isAllowed(app.getStatus(), newStatus)) {
            throw new IllegalArgumentException(
                    "Cannot change status from " + app.getStatus() + " to " + newStatus);
        }
        applicationRepository.updateStatus(applicationId, newStatus);
    }

    private Opportunity requireOwnedOpportunity(ObjectId companyUserId, ObjectId opportunityId) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new IllegalArgumentException("Create your company profile first"));
        Opportunity opp = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found"));

        if (!company.getId().equals(opp.getCompanyId())) {
            throw new IllegalArgumentException("This is not your opportunity");
        }
        return opp;
    }

    private static boolean isAllowed(ApplicationStatus from, ApplicationStatus to) {
        return switch (from) {
            case APPLIED -> to == ApplicationStatus.SHORTLISTED
                    || to == ApplicationStatus.REJECTED;
            case SHORTLISTED -> to == ApplicationStatus.INTERVIEW
                    || to == ApplicationStatus.SELECTED
                    || to == ApplicationStatus.REJECTED;
            case INTERVIEW -> to == ApplicationStatus.SELECTED
                    || to == ApplicationStatus.REJECTED;
            case SELECTED, REJECTED, OFFER_EXTENDED, OFFER_ACCEPTED, OFFER_REJECTED -> false;
        };
    }
}