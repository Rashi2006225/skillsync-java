package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Company;
import com.skillsynch.model.MatchResult;
import com.skillsynch.model.OpportunityType;
import com.skillsynch.model.RequiredSkill;
import com.skillsynch.model.Role;
import com.skillsynch.model.Student;
import com.skillsynch.model.User;
import com.skillsynch.repository.SkillRepository;
import com.skillsynch.repository.UserRepository;
import com.skillsynch.service.AuthService;
import com.skillsynch.service.CompanyService;
import com.skillsynch.service.MatchingService;
import com.skillsynch.service.OpportunityService;
import com.skillsynch.service.StudentService;

import java.time.LocalDate;
import java.util.List;

/** Needs the test student from AuthServiceTest + StudentServiceTest. Safe to re-run. */
public class CompanyOpportunityTest {

    public static void main(String[] args) {
        new SkillRepository().seedDefaults();

        AuthService auth = new AuthService();
        CompanyService companyService = new CompanyService();
        OpportunityService opportunityService = new OpportunityService();

        String email = "hr@acme-tech.com";
        try {
            auth.register(email, "Acme@12345", Role.COMPANY);
            System.out.println("0. Company user registered");
        } catch (IllegalArgumentException e) {
            System.out.println("0. Register skipped: " + e.getMessage());
        }
        User companyUser = auth.login(email, "Acme@12345").orElseThrow();

        try {
            companyService.createProfile(companyUser.getId(), "Acme Tech",
                    "https://acme.example", "Product company");
            System.out.println("1. Company profile created");
        } catch (IllegalArgumentException e) {
            System.out.println("1. Profile skipped: " + e.getMessage());
        }

        Company company = companyService.getProfile(companyUser.getId()).orElseThrow();
        if (!company.isApproved()) {
            try {
                postBackendIntern(opportunityService, companyUser);
            } catch (IllegalArgumentException e) {
                System.out.println("2. Blocked before approval: " + e.getMessage());
            }
            companyService.approve(company.getId());
            System.out.println("3. Approved by admin");
        } else {
            System.out.println("2-3. Company already approved");
        }

        if (opportunityService.listByCompany(companyUser.getId()).isEmpty()) {
            postBackendIntern(opportunityService, companyUser);
            System.out.println("4. Opportunity posted");
        } else {
            System.out.println("4. Opportunity already posted, skipped");
        }

        User studentUser = new UserRepository().findByEmail("test.student@thapar.edu")
                .orElseThrow(() -> new IllegalStateException("Run AuthServiceTest first"));
        Student student = new StudentService().getProfile(studentUser.getId())
                .orElseThrow(() -> new IllegalStateException("Run StudentServiceTest first"));

        System.out.println("5. Recommendations for " + student.getName() + ":");
        for (MatchingService.Recommendation r :
                new MatchingService().rankOpportunities(student, opportunityService.listOpen())) {
            MatchResult res = r.result();
            System.out.println("   " + r.opportunity().getTitle() + " - " + res.score() + "% - "
                    + (res.eligible() ? "ELIGIBLE" : "NOT ELIGIBLE " + res.blockers()));
        }

        MongoConfig.close();
    }

    private static void postBackendIntern(OpportunityService service, User companyUser) {
        service.post(companyUser.getId(), "Backend Intern", "Build REST APIs",
                OpportunityType.INTERNSHIP, 7.0,
                List.of("COE", "COPC"),
                List.of(new RequiredSkill("java", 4, 3, true),
                        new RequiredSkill("mongodb", 3, 2, false)),
                LocalDate.now().plusDays(30));
    }
}
