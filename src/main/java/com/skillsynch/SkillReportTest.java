package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.User;
import com.skillsynch.repository.UserRepository;
import com.skillsynch.service.AdminSkillService;
import com.skillsynch.service.AuthService;
import com.skillsynch.service.ReportService;
import org.bson.types.ObjectId;

/** Needs an admin account and the data of the earlier tests. Leaves the skill list unchanged. */
public class SkillReportTest {

    public static void main(String[] args) {
        AdminSkillService skills = new AdminSkillService();
        ReportService reports = new ReportService();

        User admin = new UserRepository().findByEmail("admin@skillsynch.com")
                .orElseThrow(() -> new IllegalStateException("Run CreateAdmin first"));
        User company = new AuthService().login("hr@acme-tech.com", "Acme@12345")
                .orElseThrow(() -> new IllegalStateException("Run CompanyOpportunityTest first"));
        ObjectId adminId = admin.getId();

        System.out.println("1. A company tries to list skills:");
        step(() -> skills.listSkills(company.getId()));

        System.out.println("2. Add the skill 'Flutter':");
        step(() -> skills.addSkill(adminId, "Flutter", "Mobile"));
        System.out.println("3. Add 'flutter' again:");
        step(() -> skills.addSkill(adminId, "flutter", "Mobile"));
        System.out.println("4. Add a skill named '!':");
        step(() -> skills.addSkill(adminId, "!", "Mobile"));
        System.out.println("5. Add a skill with an empty name:");
        step(() -> skills.addSkill(adminId, "   ", "Mobile"));

        System.out.println("6. Skills known to the admin: " + skills.listSkills(adminId).size());
        for (AdminSkillService.SkillUsage u : skills.listSkills(adminId)) {
            if (u.skill().name().equals("java") || u.skill().name().equals("flutter")) {
                System.out.println("   " + u.skill().displayName() + " (" + u.skill().category() + "): "
                        + u.students() + " student(s), " + u.opportunities() + " posting(s)");
            }
        }

        System.out.println("7. Delete 'java' (it is in use):");
        step(() -> skills.deleteSkill(adminId, "java"));
        System.out.println("8. Delete 'flutter' (unused):");
        step(() -> skills.deleteSkill(adminId, "flutter"));
        System.out.println("9. Delete 'flutter' again:");
        step(() -> skills.deleteSkill(adminId, "flutter"));

        System.out.println("10. A company tries to read the report:");
        step(() -> reports.placementReport(company.getId()));

        ReportService.Report r = reports.placementReport(adminId);
        System.out.println("11. Report:");
        System.out.println("   students=" + r.students() + "  applied=" + r.studentsApplied()
                + "  placed=" + r.studentsPlaced() + "  avgCgpaPlaced=" + r.averageCgpaPlaced());
        System.out.println("   companies=" + r.companies() + "  approved=" + r.approvedCompanies()
                + "  opportunities=" + r.opportunities() + "  openPositions=" + r.openPositions());
        System.out.println("   opportunities by status: " + r.opportunitiesByStatus());
        System.out.println("   applications by status: " + r.applicationsByStatus());
        System.out.println("   offers by status: " + r.offersByStatus());
        for (ReportService.BranchRow b : r.branches()) {
            System.out.println("   branch " + b.branch() + ": " + b.placed() + " placed of " + b.students());
        }
        for (ReportService.CompanyStat c : r.companyStats()) {
            System.out.println("   company " + c.company() + ": postings=" + c.postings()
                    + " applications=" + c.applications() + " offers=" + c.offers() + " accepted=" + c.accepted());
        }

        MongoConfig.close();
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
