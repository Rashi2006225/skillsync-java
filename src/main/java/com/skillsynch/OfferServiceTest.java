package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.ApplicationStatus;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.User;
import com.skillsynch.service.ApplicationService;
import com.skillsynch.service.AuthService;
import com.skillsynch.service.OfferService;
import com.skillsynch.service.OpportunityService;
import org.bson.types.ObjectId;

import java.time.LocalDate;

/** Needs the data from the earlier tests. Safe to run again. */
public class OfferServiceTest {

    public static void main(String[] args) {
        AuthService auth = new AuthService();
        ApplicationService applications = new ApplicationService();
        OfferService offers = new OfferService();

        User company = auth.login("hr@acme-tech.com", "Acme@12345")
                .orElseThrow(() -> new IllegalStateException("Run CompanyOpportunityTest first"));
        User student = auth.login("test.student@thapar.edu", "Test@12345")
                .orElseThrow(() -> new IllegalStateException("Run AuthServiceTest first"));

        // assigned only once, so lambdas below may use it
        final ObjectId appId = findTestStudentApplication(company, applications);

        System.out.println("1. Interview stage:");
        step(() -> applications.updateStatus(company.getId(), appId, ApplicationStatus.INTERVIEW));
        System.out.println("2. Select:");
        step(() -> applications.updateStatus(company.getId(), appId, ApplicationStatus.SELECTED));

        System.out.println("3. Past joining date:");
        step(() -> offers.createOffer(company.getId(), appId, LocalDate.now().minusDays(1)));
        System.out.println("4. Send offer:");
        step(() -> offers.createOffer(company.getId(), appId, LocalDate.now().plusDays(45)));
        System.out.println("5. Send offer again:");
        step(() -> offers.createOffer(company.getId(), appId, LocalDate.now().plusDays(45)));

        System.out.println("6. Student offers:");
        for (OfferService.StudentOfferRow r : offers.listStudentOffers(student.getId())) {
            System.out.println("   " + r.title() + " | " + r.companyName() + " | joining "
                    + r.offer().getJoiningDate() + " | " + r.offer().getStatus());

            if (r.offer().getStatus().name().equals("PENDING")) {
                System.out.println("7. Student accepts:");
                step(() -> offers.respond(student.getId(), r.offer().getId(), true));
                System.out.println("8. Student answers again:");
                step(() -> offers.respond(student.getId(), r.offer().getId(), false));
            }
        }

        System.out.println("9. Company view of offers:");
        for (OfferService.CompanyOfferRow r : offers.listCompanyOffers(company.getId())) {
            System.out.println("   " + r.studentName() + " | " + r.title() + " | " + r.offer().getStatus());
        }

        System.out.println("10. Application status now:");
        for (ApplicationService.MyApplication a : applications.listMyApplicationDetails(student.getId())) {
            System.out.println("   " + a.title() + " | " + a.application().getStatus());
        }

        MongoConfig.close();
    }

    /** Looks through the company's opportunities for the application of "Test Student". */
    private static ObjectId findTestStudentApplication(User company, ApplicationService applications) {
        ObjectId found = null;
        for (Opportunity o : new OpportunityService().listByCompany(company.getId())) {
            for (ApplicationService.Applicant a : applications.listApplicants(company.getId(), o.getId())) {
                if (a.student().getName().equals("Test Student")) {
                    found = a.application().getId();
                }
            }
        }
        if (found == null) {
            throw new IllegalStateException("Run ApplicationServiceTest first");
        }
        return found;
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