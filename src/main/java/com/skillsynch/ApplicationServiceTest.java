package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Application;
import com.skillsynch.model.ApplicationStatus;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.Role;
import com.skillsynch.model.User;
import com.skillsynch.repository.SkillRepository;
import com.skillsynch.service.ApplicationService;
import com.skillsynch.service.AuthService;
import com.skillsynch.service.OpportunityService;
import com.skillsynch.service.StudentService;
import org.bson.types.ObjectId;

/** Needs the data from the earlier tests (test student + Acme company + Backend Intern). */
public class ApplicationServiceTest {

    public static void main(String[] args) {
        new SkillRepository().seedDefaults();

        AuthService auth = new AuthService();
        StudentService studentService = new StudentService();
        ApplicationService applications = new ApplicationService();

        User companyUser = auth.login("hr@acme-tech.com", "Acme@12345")
                .orElseThrow(() -> new IllegalStateException("Run CompanyOpportunityTest first"));
        User goodUser = auth.login("test.student@thapar.edu", "Test@12345")
                .orElseThrow(() -> new IllegalStateException("Run AuthServiceTest first"));
        Opportunity job = new OpportunityService().listByCompany(companyUser.getId())
                .stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("Run CompanyOpportunityTest first"));

        // A second student who does NOT meet the requirements
        String weakEmail = "weak.student@thapar.edu";
        try {
            auth.register(weakEmail, "Weak@12345", Role.STUDENT);
        } catch (IllegalArgumentException e) {
            // already registered from an earlier run - fine
        }
        User weakUser = auth.login(weakEmail, "Weak@12345").orElseThrow();
        try {
            studentService.createProfile(weakUser.getId(), "Weak Student", "102497002", "ece", 1, 6.0);
        } catch (IllegalArgumentException e) {
            // profile already exists - fine
        }

        try {
            Application a = applications.apply(goodUser.getId(), job.getId());
            System.out.println("1. Applied, saved match score " + a.getMatchScore());
        } catch (IllegalArgumentException e) {
            System.out.println("1. Skipped: " + e.getMessage());
        }

        try {
            applications.apply(goodUser.getId(), job.getId());
        } catch (IllegalArgumentException e) {
            System.out.println("2. Second apply rejected: " + e.getMessage());
        }

        try {
            applications.apply(weakUser.getId(), job.getId());
        } catch (IllegalArgumentException e) {
            System.out.println("3. Ineligible student rejected: " + e.getMessage());
        }

        System.out.println("4. Applicants for " + job.getTitle() + " (best first):");
        ObjectId goodApplicationId = null;
        for (ApplicationService.Applicant ap : applications.listApplicants(companyUser.getId(), job.getId())) {
            System.out.println("   " + ap.student().getName() + " | "
                    + ap.application().getMatchScore() + "% | " + ap.application().getStatus());
            if (ap.student().getName().equals("Test Student")) {
                goodApplicationId = ap.application().getId();
            }
        }

        try {
            applications.updateStatus(companyUser.getId(), goodApplicationId, ApplicationStatus.SHORTLISTED);
            System.out.println("5. Shortlisted Test Student");
        } catch (IllegalArgumentException e) {
            System.out.println("5. Shortlist skipped: " + e.getMessage());
        }

        try {
            applications.updateStatus(companyUser.getId(), goodApplicationId, ApplicationStatus.APPLIED);
        } catch (IllegalArgumentException e) {
            System.out.println("6. Invalid change rejected: " + e.getMessage());
        }

        System.out.println("7. My applications (as the student):");
        for (Application a : applications.listMyApplications(goodUser.getId())) {
            System.out.println("   " + a.getMatchScore() + "% | " + a.getStatus());
        }

        MongoConfig.close();
    }
}