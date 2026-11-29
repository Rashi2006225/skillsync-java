package com.skillsynch.service;

import com.mongodb.MongoGridFSException;
import com.skillsynch.model.Application;
import com.skillsynch.model.Company;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.SkillEntry;
import com.skillsynch.model.Student;
import com.skillsynch.repository.ApplicationRepository;
import com.skillsynch.repository.CompanyRepository;
import com.skillsynch.repository.OpportunityRepository;
import com.skillsynch.repository.ResumeFileRepository;
import com.skillsynch.repository.SkillRepository;
import com.skillsynch.repository.StudentRepository;
import com.skillsynch.util.ResumeTextExtractor;
import org.bson.types.ObjectId;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResumeService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;

    /** skills = what was found in the resume; current = skills (and levels) already in the profile. */
    public record Analysis(List<SkillExtractor.SuggestedSkill> skills, Map<String, Integer> current) {
    }

    private final SkillRepository skillRepository = new SkillRepository();
    private final StudentRepository studentRepository = new StudentRepository();
    private final ApplicationRepository applicationRepository = new ApplicationRepository();
    private final OpportunityRepository opportunityRepository = new OpportunityRepository();
    private final CompanyRepository companyRepository = new CompanyRepository();
    private final ResumeFileRepository fileRepository = new ResumeFileRepository();
    private final SkillExtractor extractor = new SkillExtractor();

    // ---------------- skills from a resume (nothing is stored) ----------------

    /** Reads the resume and suggests skills. Nothing is saved here. */
    public Analysis analyze(ObjectId studentUserId, Path resumeFile) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new IllegalArgumentException("Create your profile first"));

        String text = ResumeTextExtractor.extract(resumeFile);
        List<SkillExtractor.SuggestedSkill> found = extractor.extract(text, skillRepository.findAll());

        Map<String, Integer> current = new HashMap<>();
        for (SkillEntry entry : student.getSkills()) {
            current.put(entry.name(), entry.level());
        }
        return new Analysis(found, current);
    }

    // ---------------- the stored resume ----------------

    /** Stores a PDF or DOCX in MongoDB and replaces the old one. Returns the file name. */
    public String uploadResume(ObjectId studentUserId, Path file) {
        Student student = requireStudent(studentUserId);

        String name = file.getFileName().toString();
        String lower = name.toLowerCase();
        boolean pdf = lower.endsWith(".pdf");
        boolean docx = lower.endsWith(".docx");
        if (!pdf && !docx) {
            throw new IllegalArgumentException("Please choose a PDF or DOCX file");
        }

        try {
            if (Files.size(file) > MAX_BYTES) {
                throw new IllegalArgumentException("The file is too large (maximum 5 MB)");
            }
            if (!hasExpectedHeader(file, pdf)) {
                throw new IllegalArgumentException(
                        "This file does not look like a valid " + (pdf ? "PDF" : "DOCX") + " document");
            }

            ObjectId newId = fileRepository.store(name, file, student.getId());
            ObjectId oldId = student.getResumeFileId();
            studentRepository.setResume(student.getId(), newId, name);
            if (oldId != null) {
                fileRepository.deleteQuietly(oldId);
            }
            return name;

        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read the file.", e);
        }
    }

    /** Copies the student's own resume to target. */
    public void downloadMyResume(ObjectId studentUserId, Path target) {
        copyResume(requireStudent(studentUserId), target, "You have not uploaded a resume yet");
    }

    /** A company may read a resume only if the student applied to one of its opportunities. */
    public void downloadApplicantResume(ObjectId companyUserId, ObjectId applicationId, Path target) {
        Company company = companyRepository.findByUserId(companyUserId)
                .orElseThrow(() -> new IllegalArgumentException("Create your company profile first"));
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));
        Opportunity opportunity = opportunityRepository.findById(application.getOpportunityId())
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found"));

        if (!company.getId().equals(opportunity.getCompanyId())) {
            throw new IllegalArgumentException("This is not your opportunity");
        }
        Student student = studentRepository.findById(application.getStudentId())
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        copyResume(student, target, "This student has not uploaded a resume");
    }

    public void removeMyResume(ObjectId studentUserId) {
        Student student = requireStudent(studentUserId);
        if (student.getResumeFileId() == null) {
            throw new IllegalArgumentException("You have not uploaded a resume yet");
        }
        studentRepository.clearResume(student.getId());
        fileRepository.deleteQuietly(student.getResumeFileId());
    }

    private void copyResume(Student student, Path target, String missingMessage) {
        if (student.getResumeFileId() == null) {
            throw new IllegalArgumentException(missingMessage);
        }
        try {
            fileRepository.copyTo(student.getResumeFileId(), target);
        } catch (MongoGridFSException e) {
            throw new IllegalArgumentException("The resume file could not be found. Please upload it again.", e);
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not save the file on this computer.", e);
        }
    }

    private Student requireStudent(ObjectId studentUserId) {
        return studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new IllegalArgumentException("Create your profile first"));
    }

    /** A PDF starts with "%PDF", a DOCX (a zip file) with "PK" and two more bytes. */
    private static boolean hasExpectedHeader(Path file, boolean pdf) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] h = in.readNBytes(4);
            if (h.length < 4) {
                return false;
            }
            if (pdf) {
                return h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F';
            }
            return h[0] == 'P' && h[1] == 'K' && h[2] == 3 && h[3] == 4;
        }
    }
}