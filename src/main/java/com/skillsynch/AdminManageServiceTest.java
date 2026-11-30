package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Role;
import com.skillsynch.model.User;
import com.skillsynch.repository.UserRepository;
import com.skillsynch.service.AdminManageService;
import com.skillsynch.service.ApplicationService;
import com.skillsynch.service.AuthService;
import com.skillsynch.service.ResumeService;
import com.skillsynch.service.StudentService;
import org.bson.types.ObjectId;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Needs the data from the earlier tests and an admin account. Restores what it changes. */
public class AdminManageServiceTest {

    public static void main(String[] args) throws IOException {
        AuthService auth = new AuthService();
        AdminManageService manage = new AdminManageService();

        User admin = new UserRepository().findByEmail("admin@skillsynch.com")
                .orElseThrow(() -> new IllegalStateException("Run CreateAdmin first"));
        User company = auth.login("hr@acme-tech.com", "Acme@12345")
                .orElseThrow(() -> new IllegalStateException("Run CompanyOpportunityTest first"));

        System.out.println("1. A company tries to list students:");
        step(() -> manage.listStudents(company.getId(), ""));

        System.out.println("2. What the admin sees:");
        System.out.println("   students=" + manage.listStudents(admin.getId(), "").size()
                + "  (search 'test' -> " + manage.listStudents(admin.getId(), "test").size() + ")");
        System.out.println("   companies=" + manage.listCompanies(admin.getId(), "", "All").size()
                + "  approved=" + manage.listCompanies(admin.getId(), "", "Approved").size()
                + "  waiting=" + manage.listCompanies(admin.getId(), "", "Waiting").size());
        System.out.println("   opportunities=" + manage.listOpportunities(admin.getId(), "", "All").size()
                + "  open=" + manage.listOpportunities(admin.getId(), "", "OPEN").size());
        System.out.println("   applications=" + manage.listApplications(admin.getId(), "", "All").size()
                + "  offers=" + manage.listOffers(admin.getId(), "", "All").size());

        // ----- revoke and restore a company -----
        ObjectId acmeId = manage.listCompanies(admin.getId(), "acme", "All").get(0).company().getId();
        System.out.println("3. Revoke Acme's approval, then restore it:");
        try {
            manage.setCompanyApproved(admin.getId(), acmeId, false);
            System.out.println("   after revoke, waiting companies named acme = "
                    + manage.listCompanies(admin.getId(), "acme", "Waiting").size());
        } finally {
            manage.setCompanyApproved(admin.getId(), acmeId, true);
        }
        System.out.println("   after restore, approved companies named acme = "
                + manage.listCompanies(admin.getId(), "acme", "Approved").size());

        // ----- close and reopen an opportunity -----
        List<AdminManageService.OpportunityRow> open = manage.listOpportunities(admin.getId(), "", "OPEN");
        if (open.isEmpty()) {
            System.out.println("4. No open opportunity to close - skipped");
        } else {
            ObjectId oppId = open.get(0).opportunity().getId();
            System.out.println("4. Close and reopen '" + open.get(0).opportunity().getTitle() + "':");
            try {
                step(() -> manage.setOpportunityOpen(admin.getId(), oppId, false));
                System.out.println("   closing again:");
                step(() -> manage.setOpportunityOpen(admin.getId(), oppId, false));
            } finally {
                manage.setOpportunityOpen(admin.getId(), oppId, true);
            }
            System.out.println("   open opportunities after reopening = "
                    + manage.listOpportunities(admin.getId(), "", "OPEN").size());
        }

        // ----- delete a throwaway student with everything attached -----
        String email = "delete.me@thapar.edu";
        try {
            auth.register(email, "Delete@1234", Role.STUDENT);
        } catch (IllegalArgumentException e) {
            // already there from an earlier run - fine
        }
        User temp = auth.login(email, "Delete@1234").orElseThrow();
        StudentService students = new StudentService();
        try {
            students.createProfile(temp.getId(), "Delete Me", "999", "coe", 2, 8.0);
        } catch (IllegalArgumentException e) {
            // profile already exists - fine
        }
        students.setSkill(temp.getId(), "java", 4);

        Path pdf = Files.createTempFile("delete-me", ".pdf");
        Files.write(pdf, "%PDF-1.4 demo".getBytes(StandardCharsets.UTF_8));
        new ResumeService().uploadResume(temp.getId(), pdf);
        Files.deleteIfExists(pdf);

        boolean applied = tryApply(temp);
        System.out.println("5. Throwaway student created with a resume, applied = " + applied);
        System.out.println("   admin sees applications of 'delete me': "
                + manage.listApplications(admin.getId(), "delete me", "All").size());

        ObjectId studentId = students.getProfile(temp.getId()).orElseThrow().getId();
        System.out.println("6. Admin deletes the student:");
        step(() -> manage.deleteStudent(admin.getId(), studentId));
        System.out.println("   students named 'delete me' left: "
                + manage.listStudents(admin.getId(), "delete me").size());
        System.out.println("   applications of 'delete me' left: "
                + manage.listApplications(admin.getId(), "delete me", "All").size());
        System.out.println("   can the student still log in: " + auth.login(email, "Delete@1234").isPresent());

        MongoConfig.close();
    }

    private static boolean tryApply(User student) {
        ApplicationService applications = new ApplicationService();
        for (ApplicationService.OpportunityCard card : applications.browseOpportunities(student.getId())) {
            if (card.result().eligible() && !card.applied()) {
                try {
                    applications.apply(student.getId(), card.opportunity().getId());
                    return true;
                } catch (IllegalArgumentException e) {
                    return false;
                }
            }
        }
        return false;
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
