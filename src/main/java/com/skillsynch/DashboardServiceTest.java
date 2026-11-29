package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.User;
import com.skillsynch.service.ApplicationService;
import com.skillsynch.service.AuthService;
import com.skillsynch.service.DashboardService;

/** Needs the data from the earlier tests. Only reads, changes nothing. */
public class DashboardServiceTest {

    public static void main(String[] args) {
        AuthService auth = new AuthService();
        DashboardService dashboard = new DashboardService();

        User student = auth.login("test.student@thapar.edu", "Test@12345")
                .orElseThrow(() -> new IllegalStateException("Run AuthServiceTest first"));
        User company = auth.login("hr@acme-tech.com", "Acme@12345")
                .orElseThrow(() -> new IllegalStateException("Run CompanyOpportunityTest first"));

        DashboardService.StudentSummary s = dashboard.studentSummary(student.getId());
        System.out.println("Student dashboard:");
        System.out.println("  profile=" + s.hasProfile() + "  skills=" + s.skillCount() + "  resume=" + s.hasResume());
        System.out.println("  open=" + s.openOpportunities() + "  eligible=" + s.eligibleOpportunities());
        System.out.println("  applications=" + s.applications() + "  inProgress=" + s.inProgress());
        System.out.println("  pendingOffers=" + s.pendingOffers() + "  acceptedOffers=" + s.acceptedOffers());

        DashboardService.CompanySummary c = dashboard.companySummary(company.getId());
        System.out.println("Company dashboard:");
        System.out.println("  profile=" + c.hasProfile() + "  approved=" + c.approved());
        System.out.println("  postings=" + c.postings() + "  pending=" + c.pendingPostings() + "  open=" + c.openPostings());
        System.out.println("  applications=" + c.applications() + "  inProgress=" + c.inProgress()
                + "  selected=" + c.selected());
        System.out.println("  pendingOffers=" + c.pendingOffers() + "  acceptedOffers=" + c.acceptedOffers());

        System.out.println("Shortlisted list of the company:");
        for (ApplicationService.ShortlistedRow row : new ApplicationService().listShortlisted(company.getId())) {
            System.out.println("  " + row.student().getName() + " | " + row.opportunity().getTitle()
                    + " | " + row.application().getStatus());
        }

        MongoConfig.close();
    }
}
