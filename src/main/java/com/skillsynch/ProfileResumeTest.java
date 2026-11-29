package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.User;
import com.skillsynch.service.ApplicationService;
import com.skillsynch.service.AuthService;
import com.skillsynch.service.CompanyService;
import com.skillsynch.service.OpportunityService;
import com.skillsynch.service.ResumeService;
import com.skillsynch.service.StudentService;
import org.bson.types.ObjectId;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** Needs the data from the earlier tests. Safe to run again. */
public class ProfileResumeTest {

    public static void main(String[] args) throws IOException {
        AuthService auth = new AuthService();
        StudentService students = new StudentService();
        CompanyService companies = new CompanyService();
        ResumeService resumes = new ResumeService();

        User student = auth.login("test.student@thapar.edu", "Test@12345")
                .orElseThrow(() -> new IllegalStateException("Run AuthServiceTest first"));
        User company = auth.login("hr@acme-tech.com", "Acme@12345")
                .orElseThrow(() -> new IllegalStateException("Run CompanyOpportunityTest first"));

        // ----- profile edit -----
        System.out.println("1. Student edits CGPA to 8.7:");
        step(() -> students.updateProfile(student.getId(), "Test Student", "102497001", "coe", 2, 8.7));
        System.out.println("   CGPA now " + students.getProfile(student.getId()).orElseThrow().getCgpa());
        System.out.println("2. Year 7:");
        step(() -> students.updateProfile(student.getId(), "Test Student", "102497001", "coe", 7, 8.5));
        System.out.println("3. CGPA 11:");
        step(() -> students.updateProfile(student.getId(), "Test Student", "102497001", "coe", 2, 11));
        step(() -> students.updateProfile(student.getId(), "Test Student", "102497001", "coe", 2, 8.5)); // restore
        System.out.println("   CGPA restored to " + students.getProfile(student.getId()).orElseThrow().getCgpa());

        System.out.println("4. Company edits industry:");
        step(() -> companies.updateProfile(company.getId(), "Acme Tech", "Software",
                "https://acme.example", "Product company"));
        System.out.println("   industry now " + companies.getProfile(company.getId()).orElseThrow().getIndustry());

        // ----- resume -----
        Path pdf = Files.createTempFile("test-resume", ".pdf");
        Files.write(pdf, "%PDF-1.4 demo resume".getBytes(StandardCharsets.UTF_8));
        Path txt = Files.createTempFile("test-resume", ".txt");
        Files.write(txt, "plain text".getBytes(StandardCharsets.UTF_8));
        Path fakePdf = Files.createTempFile("fake-resume", ".pdf");
        Files.write(fakePdf, "hello, I am not a pdf".getBytes(StandardCharsets.UTF_8));
        Path docx = Files.createTempFile("test-resume", ".docx");
        Files.write(docx, new byte[]{0x50, 0x4B, 3, 4, 1, 2, 3});

        System.out.println("5. Upload a PDF resume:");
        step(() -> resumes.uploadResume(student.getId(), pdf));
        System.out.println("6. Skills still in the profile: "
                + students.getProfile(student.getId()).orElseThrow().getSkills().size());

        Path copy = Files.createTempFile("downloaded", ".pdf");
        resumes.downloadMyResume(student.getId(), copy);
        System.out.println("7. Download gives the same bytes: "
                + Arrays.equals(Files.readAllBytes(pdf), Files.readAllBytes(copy)));

        System.out.println("8. A .txt file:");
        step(() -> resumes.uploadResume(student.getId(), txt));
        System.out.println("9. A .pdf that is not really a PDF:");
        step(() -> resumes.uploadResume(student.getId(), fakePdf));

        final ObjectId appId = findTestStudentApplication(company);
        Path forCompany = Files.createTempFile("company-copy", ".pdf");
        resumes.downloadApplicantResume(company.getId(), appId, forCompany);
        System.out.println("10. Company reads the applicant's resume: "
                + Arrays.equals(Files.readAllBytes(pdf), Files.readAllBytes(forCompany)));

        System.out.println("11. Replace with a DOCX:");
        step(() -> resumes.uploadResume(student.getId(), docx));
        System.out.println("    resume file name now: "
                + students.getProfile(student.getId()).orElseThrow().getResumeFileName().replaceAll("\\d+", "N"));

        System.out.println("12. Remove the resume:");
        step(() -> resumes.removeMyResume(student.getId()));
        System.out.println("13. Download after removing:");
        step(() -> resumes.downloadMyResume(student.getId(), copy));

        for (Path p : new Path[]{pdf, txt, fakePdf, docx, copy, forCompany}) {
            Files.deleteIfExists(p);
        }
        MongoConfig.close();
    }

    private static ObjectId findTestStudentApplication(User company) {
        ApplicationService applications = new ApplicationService();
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