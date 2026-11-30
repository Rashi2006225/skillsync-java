package com.skillsynch.service;

import com.skillsynch.model.Application;
import com.skillsynch.model.Company;
import com.skillsynch.model.Offer;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.OpportunityStatus;
import com.skillsynch.model.Student;
import com.skillsynch.model.User;
import com.skillsynch.repository.ApplicationRepository;
import com.skillsynch.repository.CompanyRepository;
import com.skillsynch.repository.OfferRepository;
import com.skillsynch.repository.OpportunityRepository;
import com.skillsynch.repository.ResumeFileRepository;
import com.skillsynch.repository.StudentRepository;
import com.skillsynch.repository.UserRepository;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Admin-only screens that list, search and manage everything on the platform. */
public class AdminManageService {

    public record StudentRow(Student student, String email, int applications) {
    }

    public record CompanyRow(Company company, String email, int postings) {
    }

    public record OpportunityRow(Opportunity opportunity, String companyName, int applications, int offers) {
    }

    public record ApplicationRow(Application application, String studentName, String title, String companyName) {
    }

    public record OfferRow(Offer offer, String studentName, String companyName, String title) {
    }

    private final AdminAccess access = new AdminAccess();
    private final UserRepository userRepository = new UserRepository();
    private final StudentRepository studentRepository = new StudentRepository();
    private final CompanyRepository companyRepository = new CompanyRepository();
    private final OpportunityRepository opportunityRepository = new OpportunityRepository();
    private final ApplicationRepository applicationRepository = new ApplicationRepository();
    private final OfferRepository offerRepository = new OfferRepository();
    private final ResumeFileRepository resumeFileRepository = new ResumeFileRepository();

    // ---------------- students ----------------

    public List<StudentRow> listStudents(ObjectId adminUserId, String query) {
        access.require(adminUserId);

        Map<ObjectId, Integer> applicationCounts = new HashMap<>();
        for (Application a : applicationRepository.findAll()) {
            applicationCounts.merge(a.getStudentId(), 1, Integer::sum);
        }

        List<StudentRow> rows = new ArrayList<>();
        for (Student s : studentRepository.findAll()) {
            String email = userRepository.findById(s.getUserId()).map(User::getEmail).orElse("");
            if (matches(query, s.getName(), s.getRollNo(), s.getBranch(), email)) {
                rows.add(new StudentRow(s, email, applicationCounts.getOrDefault(s.getId(), 0)));
            }
        }
        rows.sort((a, b) -> a.student().getName().compareToIgnoreCase(b.student().getName()));
        return rows;
    }

    /** Removes the student completely: offers, applications, resume file, profile and login account. */
    public void deleteStudent(ObjectId adminUserId, ObjectId studentId) {
        access.require(adminUserId);

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        offerRepository.deleteByStudentId(student.getId());
        applicationRepository.deleteByStudentId(student.getId());
        if (student.getResumeFileId() != null) {
            resumeFileRepository.deleteQuietly(student.getResumeFileId());
        }
        studentRepository.delete(student.getId());
        userRepository.delete(student.getUserId());
    }

    // ---------------- companies ----------------

    /** filter: "All", "Approved" or "Waiting". */
    public List<CompanyRow> listCompanies(ObjectId adminUserId, String query, String filter) {
        access.require(adminUserId);

        Map<ObjectId, Integer> postingCounts = new HashMap<>();
        for (Opportunity o : opportunityRepository.findAll()) {
            postingCounts.merge(o.getCompanyId(), 1, Integer::sum);
        }

        List<CompanyRow> rows = new ArrayList<>();
        for (Company c : companyRepository.findAll()) {
            if ("Approved".equals(filter) && !c.isApproved()) {
                continue;
            }
            if ("Waiting".equals(filter) && c.isApproved()) {
                continue;
            }
            String email = userRepository.findById(c.getUserId()).map(User::getEmail).orElse("");
            if (matches(query, c.getName(), c.getIndustry(), c.getWebsite(), email)) {
                rows.add(new CompanyRow(c, email, postingCounts.getOrDefault(c.getId(), 0)));
            }
        }
        rows.sort((a, b) -> a.company().getName().compareToIgnoreCase(b.company().getName()));
        return rows;
    }

    /** Approve (true) or revoke (false). A revoked company cannot post new opportunities. */
    public void setCompanyApproved(ObjectId adminUserId, ObjectId companyId, boolean approved) {
        access.require(adminUserId);

        companyRepository.findById(companyId)
                .orElseThrow(() -> new IllegalArgumentException("Company not found"));
        companyRepository.setApproved(companyId, approved);
    }

    // ---------------- opportunities ----------------

    /** statusFilter: "All" or an OpportunityStatus name. */
    public List<OpportunityRow> listOpportunities(ObjectId adminUserId, String query, String statusFilter) {
        access.require(adminUserId);

        Map<ObjectId, String> companyNames = new HashMap<>();
        for (Company c : companyRepository.findAll()) {
            companyNames.put(c.getId(), c.getName());
        }
        Map<ObjectId, Integer> applicationCounts = new HashMap<>();
        for (Application a : applicationRepository.findAll()) {
            applicationCounts.merge(a.getOpportunityId(), 1, Integer::sum);
        }
        Map<ObjectId, Integer> offerCounts = new HashMap<>();
        for (Offer o : offerRepository.findAll()) {
            offerCounts.merge(o.getOpportunityId(), 1, Integer::sum);
        }

        List<OpportunityRow> rows = new ArrayList<>();
        for (Opportunity o : opportunityRepository.findAll()) {
            if (!statusAllowed(statusFilter, o.getStatus().name())) {
                continue;
            }
            String company = companyNames.getOrDefault(o.getCompanyId(), "Unknown company");
            if (matches(query, o.getTitle(), company)) {
                rows.add(new OpportunityRow(o, company,
                        applicationCounts.getOrDefault(o.getId(), 0), offerCounts.getOrDefault(o.getId(), 0)));
            }
        }
        rows.sort((a, b) -> b.opportunity().getCreatedAt().compareTo(a.opportunity().getCreatedAt()));
        return rows;
    }

    /** open = true reopens a CLOSED posting, open = false closes an OPEN one. */
    public void setOpportunityOpen(ObjectId adminUserId, ObjectId opportunityId, boolean open) {
        access.require(adminUserId);

        Opportunity o = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found"));

        if (open) {
            if (o.getStatus() != OpportunityStatus.CLOSED) {
                throw new IllegalArgumentException("Only a closed posting can be reopened");
            }
            opportunityRepository.updateStatus(opportunityId, OpportunityStatus.OPEN);
        } else {
            if (o.getStatus() != OpportunityStatus.OPEN) {
                throw new IllegalArgumentException("Only an open posting can be closed");
            }
            opportunityRepository.updateStatus(opportunityId, OpportunityStatus.CLOSED);
        }
    }

    // ---------------- applications and offers (read only) ----------------

    /** statusFilter: "All" or an ApplicationStatus name. */
    public List<ApplicationRow> listApplications(ObjectId adminUserId, String query, String statusFilter) {
        access.require(adminUserId);

        Map<ObjectId, String> studentNames = studentNames();
        Map<ObjectId, Opportunity> opportunities = opportunitiesById();
        Map<ObjectId, String> companyNames = companyNames();

        List<ApplicationRow> rows = new ArrayList<>();
        for (Application a : applicationRepository.findAll()) {
            if (!statusAllowed(statusFilter, a.getStatus().name())) {
                continue;
            }
            String student = studentNames.getOrDefault(a.getStudentId(), "Unknown student");
            Opportunity o = opportunities.get(a.getOpportunityId());
            String title = o == null ? "Unknown opportunity" : o.getTitle();
            String company = o == null ? "Unknown company" : companyNames.getOrDefault(o.getCompanyId(), "Unknown company");
            if (matches(query, student, title, company)) {
                rows.add(new ApplicationRow(a, student, title, company));
            }
        }
        rows.sort((a, b) -> b.application().getAppliedAt().compareTo(a.application().getAppliedAt()));
        return rows;
    }

    /** statusFilter: "All" or an OfferStatus name. */
    public List<OfferRow> listOffers(ObjectId adminUserId, String query, String statusFilter) {
        access.require(adminUserId);

        Map<ObjectId, String> studentNames = studentNames();
        Map<ObjectId, Opportunity> opportunities = opportunitiesById();
        Map<ObjectId, String> companyNames = companyNames();

        List<OfferRow> rows = new ArrayList<>();
        for (Offer offer : offerRepository.findAll()) {
            if (!statusAllowed(statusFilter, offer.getStatus().name())) {
                continue;
            }
            String student = studentNames.getOrDefault(offer.getStudentId(), "Unknown student");
            Opportunity o = opportunities.get(offer.getOpportunityId());
            String title = o == null ? "Unknown opportunity" : o.getTitle();
            String company = o == null ? "Unknown company" : companyNames.getOrDefault(o.getCompanyId(), "Unknown company");
            if (matches(query, student, title, company)) {
                rows.add(new OfferRow(offer, student, company, title));
            }
        }
        rows.sort((a, b) -> b.offer().getCreatedAt().compareTo(a.offer().getCreatedAt()));
        return rows;
    }

    // ---------------- helpers ----------------

    private Map<ObjectId, String> studentNames() {
        Map<ObjectId, String> names = new HashMap<>();
        for (Student s : studentRepository.findAll()) {
            names.put(s.getId(), s.getName());
        }
        return names;
    }

    private Map<ObjectId, String> companyNames() {
        Map<ObjectId, String> names = new HashMap<>();
        for (Company c : companyRepository.findAll()) {
            names.put(c.getId(), c.getName());
        }
        return names;
    }

    private Map<ObjectId, Opportunity> opportunitiesById() {
        Map<ObjectId, Opportunity> map = new HashMap<>();
        for (Opportunity o : opportunityRepository.findAll()) {
            map.put(o.getId(), o);
        }
        return map;
    }

    private static boolean statusAllowed(String filter, String status) {
        return filter == null || filter.isBlank() || "All".equals(filter) || filter.equals(status);
    }

    /** An empty query matches everything; otherwise any field must contain it (ignoring case). */
    private static boolean matches(String query, String... fields) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String q = query.trim().toLowerCase();
        for (String field : fields) {
            if (field != null && field.toLowerCase().contains(q)) {
                return true;
            }
        }
        return false;
    }
}
