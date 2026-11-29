package com.skillsynch.service;

import com.skillsynch.model.Application;
import com.skillsynch.model.ApplicationStatus;
import com.skillsynch.model.Company;
import com.skillsynch.model.Offer;
import com.skillsynch.model.OfferStatus;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.OpportunityStatus;
import com.skillsynch.model.Student;
import com.skillsynch.repository.ApplicationRepository;
import com.skillsynch.repository.CompanyRepository;
import com.skillsynch.repository.OfferRepository;
import com.skillsynch.repository.OpportunityRepository;
import com.skillsynch.repository.StudentRepository;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Read-only numbers for the dashboard home screens. */
public class DashboardService {

    public record StudentSummary(boolean hasProfile, int skillCount, boolean hasResume,
                                 long openOpportunities, long eligibleOpportunities,
                                 long applications, long inProgress,
                                 long pendingOffers, long acceptedOffers) {
    }

    public record CompanySummary(boolean hasProfile, boolean approved,
                                 long postings, long pendingPostings, long openPostings,
                                 long applications, long inProgress, long selected,
                                 long pendingOffers, long acceptedOffers) {
    }

    private final StudentRepository studentRepository = new StudentRepository();
    private final CompanyRepository companyRepository = new CompanyRepository();
    private final OpportunityRepository opportunityRepository = new OpportunityRepository();
    private final ApplicationRepository applicationRepository = new ApplicationRepository();
    private final OfferRepository offerRepository = new OfferRepository();
    private final MatchingService matchingService = new MatchingService();

    public StudentSummary studentSummary(ObjectId studentUserId) {
        Student student = studentRepository.findByUserId(studentUserId).orElse(null);
        if (student == null) {
            return new StudentSummary(false, 0, false, 0, 0, 0, 0, 0, 0);
        }

        long open = 0;
        long eligible = 0;
        for (Opportunity o : opportunityRepository.findByStatus(OpportunityStatus.OPEN)) {
            if (o.getDeadline() != null && o.getDeadline().isBefore(LocalDate.now())) {
                continue; // deadline passed
            }
            open++;
            if (matchingService.match(student, o).eligible()) {
                eligible++;
            }
        }

        List<Application> applications = applicationRepository.findByStudentId(student.getId());
        long inProgress = 0;
        for (Application a : applications) {
            if (isInProgress(a.getStatus())) {
                inProgress++;
            }
        }

        long pending = 0;
        long accepted = 0;
        for (Offer offer : offerRepository.findByStudentId(student.getId())) {
            if (offer.getStatus() == OfferStatus.PENDING) {
                pending++;
            } else if (offer.getStatus() == OfferStatus.ACCEPTED) {
                accepted++;
            }
        }

        return new StudentSummary(true, student.getSkills().size(), student.getResumeFileId() != null,
                open, eligible, applications.size(), inProgress, pending, accepted);
    }

    public CompanySummary companySummary(ObjectId companyUserId) {
        Company company = companyRepository.findByUserId(companyUserId).orElse(null);
        if (company == null) {
            return new CompanySummary(false, false, 0, 0, 0, 0, 0, 0, 0, 0);
        }

        List<Opportunity> opportunities = opportunityRepository.findByCompanyId(company.getId());
        List<ObjectId> ids = new ArrayList<>();
        long pendingPostings = 0;
        long openPostings = 0;
        long applications = 0;
        long inProgress = 0;
        long selected = 0;

        for (Opportunity o : opportunities) {
            ids.add(o.getId());
            if (o.getStatus() == OpportunityStatus.PENDING) {
                pendingPostings++;
            } else if (o.getStatus() == OpportunityStatus.OPEN) {
                openPostings++;
            }
            for (Application a : applicationRepository.findByOpportunityId(o.getId())) {
                applications++;
                if (a.getStatus() == ApplicationStatus.SELECTED) {
                    selected++;
                } else if (isInProgress(a.getStatus())) {
                    inProgress++;
                }
            }
        }

        long pendingOffers = 0;
        long acceptedOffers = 0;
        for (Offer offer : offerRepository.findByOpportunityIds(ids)) {
            if (offer.getStatus() == OfferStatus.PENDING) {
                pendingOffers++;
            } else if (offer.getStatus() == OfferStatus.ACCEPTED) {
                acceptedOffers++;
            }
        }

        return new CompanySummary(true, company.isApproved(), opportunities.size(), pendingPostings,
                openPostings, applications, inProgress, selected, pendingOffers, acceptedOffers);
    }

    /** Still moving through the hiring process: shortlisted, in interview, or selected. */
    private static boolean isInProgress(ApplicationStatus status) {
        return status == ApplicationStatus.SHORTLISTED
                || status == ApplicationStatus.INTERVIEW
                || status == ApplicationStatus.SELECTED;
    }
}