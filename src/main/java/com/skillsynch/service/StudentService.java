package com.skillsynch.service;

import com.skillsynch.model.Skill;
import com.skillsynch.model.SkillEntry;
import com.skillsynch.model.Student;
import com.skillsynch.repository.SkillRepository;
import com.skillsynch.repository.StudentRepository;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class StudentService {

    private final StudentRepository studentRepository = new StudentRepository();
    private final SkillRepository skillRepository = new SkillRepository();

    public Student createProfile(ObjectId userId, String name, String rollNo,
                                 String branch, int year, double cgpa) {

        validateProfile(name, rollNo, branch, year, cgpa);
        if (studentRepository.findByUserId(userId).isPresent()) {
            throw new IllegalArgumentException("Profile already exists for this account");
        }

        Student student = new Student();
        student.setUserId(userId);
        applyProfile(student, name, rollNo, branch, year, cgpa);
        return studentRepository.insert(student);
    }

    /** Changes name, roll number, branch, year and CGPA. Skills and resume stay as they are. */
    public void updateProfile(ObjectId userId, String name, String rollNo,
                              String branch, int year, double cgpa) {

        validateProfile(name, rollNo, branch, year, cgpa);
        Student student = requireProfile(userId);
        applyProfile(student, name, rollNo, branch, year, cgpa);
        studentRepository.update(student);
    }

    public Optional<Student> getProfile(ObjectId userId) {
        return studentRepository.findByUserId(userId);
    }

    /** The master skill list, for the dropdown. */
    public List<Skill> listSkills() {
        return skillRepository.findAll();
    }

    /** Adds the skill, or changes its level if the student already has it. level: 1 to 5. */
    public void setSkill(ObjectId userId, String skillName, int level) {
        String key = normalize(skillName);

        if (!skillRepository.exists(key)) {
            throw new IllegalArgumentException("'" + skillName + "' is not in the skill list");
        }
        if (level < 1 || level > 5) {
            throw new IllegalArgumentException("Skill level must be between 1 and 5");
        }

        Student student = requireProfile(userId);
        List<SkillEntry> updated = new ArrayList<>(student.getSkills());
        updated.removeIf(e -> e.name().equals(key));
        updated.add(new SkillEntry(key, level));

        student.setSkills(updated);
        studentRepository.update(student);
    }

    public void removeSkill(ObjectId userId, String skillName) {
        String key = normalize(skillName);

        Student student = requireProfile(userId);
        List<SkillEntry> updated = new ArrayList<>(student.getSkills());
        updated.removeIf(e -> e.name().equals(key));

        student.setSkills(updated);
        studentRepository.update(student);
    }

    /** Adds or updates many skills in one save (used by the resume import). Levels are 1 to 5. */
    public void setSkills(ObjectId userId, Map<String, Integer> levels) {
        Student student = requireProfile(userId);

        Set<String> valid = new HashSet<>();
        for (Skill skill : skillRepository.findAll()) {
            valid.add(skill.name());
        }

        List<SkillEntry> updated = new ArrayList<>(student.getSkills());
        for (Map.Entry<String, Integer> entry : levels.entrySet()) {
            String key = normalize(entry.getKey());
            int level = entry.getValue();

            if (!valid.contains(key)) {
                throw new IllegalArgumentException("'" + entry.getKey() + "' is not in the skill list");
            }
            if (level < 1 || level > 5) {
                throw new IllegalArgumentException("Skill level must be between 1 and 5");
            }
            updated.removeIf(e -> e.name().equals(key));
            updated.add(new SkillEntry(key, level));
        }

        student.setSkills(updated);
        studentRepository.update(student);
    }

    private static void validateProfile(String name, String rollNo, String branch, int year, double cgpa) {
        if (isBlank(name) || isBlank(rollNo) || isBlank(branch)) {
            throw new IllegalArgumentException("Name, roll number and branch are required");
        }
        if (year < 1 || year > 4) {
            throw new IllegalArgumentException("Year must be between 1 and 4");
        }
        if (cgpa < 0 || cgpa > 10) {
            throw new IllegalArgumentException("CGPA must be between 0 and 10");
        }
    }

    private static void applyProfile(Student student, String name, String rollNo,
                                     String branch, int year, double cgpa) {
        student.setName(name.trim());
        student.setRollNo(rollNo.trim());
        student.setBranch(branch.trim().toUpperCase());
        student.setYear(year);
        student.setCgpa(cgpa);
    }

    private Student requireProfile(ObjectId userId) {
        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Create your profile first"));
    }

    // "  MongoDB " -> "mongodb"
    private static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase().replaceAll("\\s+", " ");
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
