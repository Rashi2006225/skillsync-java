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

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Placement statistics for the admin. A student counts as "placed" when at least one offer is ACCEPTED. */
public class ReportService {

    public record BranchRow(String branch, long students, long placed) {
    }

    public record CompanyStat(String company, long postings, long applications, long offers, long accepted) {
    }

    public record Report(long students, long studentsApplied, long studentsPlaced, double averageCgpaPlaced,
                         long companies, long approvedCompanies,
                         long opportunities, long openPositions,
                         Map<OpportunityStatus, Long> opportunitiesByStatus,
                         Map<ApplicationStatus, Long> applicationsByStatus,
                         Map<OfferStatus, Long> offersByStatus,
                         List<BranchRow> branches, List<CompanyStat> companyStats) {
    }

    private final AdminAccess access = new AdminAccess();
    private final StudentRepository studentRepository = new StudentRepository();
    private final CompanyRepository companyRepository = new CompanyRepository();
    private final OpportunityRepository opportunityRepository = new OpportunityRepository();
    private final ApplicationRepository applicationRepository = new ApplicationRepository();
    private final OfferRepository offerRepository = new OfferRepository();

    public Report placementReport(ObjectId adminUserId) {
        access.require(adminUserId);

        List<Student> students = studentRepository.findAll();
        List<Company> companies = companyRepository.findAll();
        List<Opportunity> opportunities = opportunityRepository.findAll();
        List<Application> applications = applicationRepository.findAll();
        List<Offer> offers = offerRepository.findAll();

        Set<ObjectId> applied = new HashSet<>();
        for (Application a : applications) {
            applied.add(a.getStudentId());
        }
        Set<ObjectId> placed = new HashSet<>();
        for (Offer offer : offers) {
            if (offer.getStatus() == OfferStatus.ACCEPTED) {
                placed.add(offer.getStudentId());
            }
        }

        double cgpaSum = 0;
        long placedCount = 0;
        for (Student s : students) {
            if (placed.contains(s.getId())) {
                cgpaSum += s.getCgpa();
                placedCount++;
            }
        }
        double averageCgpa = placedCount == 0 ? 0 : Math.round(cgpaSum / placedCount * 100.0) / 100.0;

        // counts by status, with every status present (even when 0)
        Map<OpportunityStatus, Long> opportunitiesByStatus = new EnumMap<>(OpportunityStatus.class);
        for (OpportunityStatus s : OpportunityStatus.values()) {
            opportunitiesByStatus.put(s, 0L);
        }
        long openPositions = 0;
        for (Opportunity o : opportunities) {
            opportunitiesByStatus.merge(o.getStatus(), 1L, Long::sum);
            if (o.getStatus() == OpportunityStatus.OPEN) {
                openPositions += o.getPositions();
            }
        }

        Map<ApplicationStatus, Long> applicationsByStatus = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus s : ApplicationStatus.values()) {
            applicationsByStatus.put(s, 0L);
        }
        for (Application a : applications) {
            applicationsByStatus.merge(a.getStatus(), 1L, Long::sum);
        }

        Map<OfferStatus, Long> offersByStatus = new EnumMap<>(OfferStatus.class);
        for (OfferStatus s : OfferStatus.values()) {
            offersByStatus.put(s, 0L);
        }
        for (Offer offer : offers) {
            offersByStatus.merge(offer.getStatus(), 1L, Long::sum);
        }

        // branch-wise: [students, placed]
        Map<String, long[]> byBranch = new TreeMap<>();
        for (Student s : students) {
            String branch = s.getBranch() == null || s.getBranch().isBlank() ? "?" : s.getBranch().toUpperCase();
            long[] counts = byBranch.computeIfAbsent(branch, k -> new long[2]);
            counts[0]++;
            if (placed.contains(s.getId())) {
                counts[1]++;
            }
        }
        List<BranchRow> branches = new ArrayList<>();
        for (Map.Entry<String, long[]> e : byBranch.entrySet()) {
            branches.add(new BranchRow(e.getKey(), e.getValue()[0], e.getValue()[1]));
        }

        // company-wise: [postings, applications, offers, accepted]
        Map<ObjectId, ObjectId> opportunityToCompany = new HashMap<>();
        Map<ObjectId, long[]> byCompany = new HashMap<>();
        for (Opportunity o : opportunities) {
            opportunityToCompany.put(o.getId(), o.getCompanyId());
            byCompany.computeIfAbsent(o.getCompanyId(), k -> new long[4])[0]++;
        }
        for (Application a : applications) {
            ObjectId companyId = opportunityToCompany.get(a.getOpportunityId());
            if (companyId != null) {
                byCompany.computeIfAbsent(companyId, k -> new long[4])[1]++;
            }
        }
        for (Offer offer : offers) {
            ObjectId companyId = opportunityToCompany.get(offer.getOpportunityId());
            if (companyId != null) {
                long[] counts = byCompany.computeIfAbsent(companyId, k -> new long[4]);
                counts[2]++;
                if (offer.getStatus() == OfferStatus.ACCEPTED) {
                    counts[3]++;
                }
            }
        }
        List<CompanyStat> companyStats = new ArrayList<>();
        long approved = 0;
        for (Company c : companies) {
            if (c.isApproved()) {
                approved++;
            }
            long[] counts = byCompany.getOrDefault(c.getId(), new long[4]);
            companyStats.add(new CompanyStat(c.getName(), counts[0], counts[1], counts[2], counts[3]));
        }
        companyStats.sort((a, b) -> {
            if (a.accepted() != b.accepted()) {
                return Long.compare(b.accepted(), a.accepted());
            }
            if (a.offers() != b.offers()) {
                return Long.compare(b.offers(), a.offers());
            }
            return a.company().compareToIgnoreCase(b.company());
        });

        return new Report(students.size(), applied.size(), placed.size(), averageCgpa,
                companies.size(), approved, opportunities.size(), openPositions,
                opportunitiesByStatus, applicationsByStatus, offersByStatus, branches, companyStats);
    }
}
