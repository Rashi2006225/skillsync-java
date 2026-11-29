package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.OpportunityType;
import com.skillsynch.model.RequiredSkill;
import com.skillsynch.model.User;
import com.skillsynch.repository.UserRepository;
import com.skillsynch.service.AdminService;
import com.skillsynch.service.AuthService;
import com.skillsynch.service.OpportunityService;

import java.time.LocalDate;
import java.util.List;

/** Needs the Acme company (CompanyOpportunityTest) and an admin account (CreateAdmin). */
public class OpportunityApprovalTest {

    public static void main(String[] args) {
        OpportunityService opportunities = new OpportunityService();
        AdminService admin = new AdminService();

        User company = new AuthService().login("hr@acme-tech.com", "Acme@12345")
                .orElseThrow(() -> new IllegalStateException("Run CompanyOpportunityTest first"));
        User adminUser = new UserRepository().findByEmail("admin@skillsynch.com")
                .orElseThrow(() -> new IllegalStateException("Run CreateAdmin first"));

        List<RequiredSkill> skills = List.of(new RequiredSkill("java", 3, 3, false));

        Opportunity first = opportunities.post(company.getId(), "Approval Test Role", "demo",
                OpportunityType.INTERNSHIP, 0, List.of(), skills, LocalDate.now().plusDays(10), 2);
        System.out.println("1. Posted, status = " + first.getStatus() + ", positions = " + first.getPositions());
        System.out.println("2. Visible to students: " + isVisible(opportunities, first));

        System.out.println("3. Company tries to approve its own posting:");
        step(() -> admin.approveOpportunity(company.getId(), first.getId()));

        boolean listed = admin.listPendingOpportunities(adminUser.getId()).stream()
                .anyMatch(p -> p.opportunity().getId().equals(first.getId()));
        System.out.println("4. Admin sees it in the pending list: " + listed);

        System.out.println("5. Admin approves:");
        step(() -> admin.approveOpportunity(adminUser.getId(), first.getId()));
        System.out.println("6. Visible to students now: " + isVisible(opportunities, first));
        System.out.println("7. Approve again:");
        step(() -> admin.approveOpportunity(adminUser.getId(), first.getId()));

        System.out.println("8. Zero positions:");
        step(() -> opportunities.post(company.getId(), "Bad Role", "demo", OpportunityType.JOB,
                0, List.of(), skills, null, 0));

        Opportunity second = opportunities.post(company.getId(), "Approval Test Role (to reject)", "demo",
                OpportunityType.JOB, 0, List.of(), skills, null, 1);
        admin.rejectOpportunity(adminUser.getId(), second.getId());
        System.out.println("9. Second posting rejected, visible to students: " + isVisible(opportunities, second));

        System.out.println("10. Cleanup (close the approved test posting):");
        step(() -> opportunities.close(company.getId(), first.getId()));

        MongoConfig.close();
    }

    private static boolean isVisible(OpportunityService service, Opportunity target) {
        return service.listOpen().stream().anyMatch(o -> o.getId().equals(target.getId()));
    }

    private static void step(Runnable action) {
        try {
            action.run();
            System.out.println("   done");
        } catch (IllegalArgumentException e) {
            System.out.println("   refused: " + e.getMessage());
        }
    }
}