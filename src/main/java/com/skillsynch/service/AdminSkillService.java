package com.skillsynch.service;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.RequiredSkill;
import com.skillsynch.model.Skill;
import com.skillsynch.model.SkillEntry;
import com.skillsynch.model.Student;
import com.skillsynch.repository.OpportunityRepository;
import com.skillsynch.repository.SkillRepository;
import com.skillsynch.repository.StudentRepository;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Admin-only management of the master skill list. */
public class AdminSkillService {

    /** A skill with the number of students who have it and of postings that ask for it. */
    public record SkillUsage(Skill skill, long students, long opportunities) {
    }

    private final AdminAccess access = new AdminAccess();
    private final SkillRepository skillRepository = new SkillRepository();
    private final StudentRepository studentRepository = new StudentRepository();
    private final OpportunityRepository opportunityRepository = new OpportunityRepository();

    public List<SkillUsage> listSkills(ObjectId adminUserId) {
        access.require(adminUserId);
        return usage();
    }

    /** The skill key is the name in lower case, for example "Flutter" becomes "flutter". */
    public Skill addSkill(ObjectId adminUserId, String displayName, String category) {
        access.require(adminUserId);

        String display = displayName == null ? "" : displayName.trim().replaceAll("\\s+", " ");
        String key = display.toLowerCase();
        if (key.length() < 2 || key.length() > 40) {
            throw new IllegalArgumentException("Skill name must be 2 to 40 characters long");
        }
        if (!key.matches("[a-z0-9][a-z0-9 .+#&/()-]*")) {
            throw new IllegalArgumentException(
                    "Skill name may contain letters, numbers, spaces and . + # & / ( ) -");
        }

        String cat = category == null ? "" : category.trim();
        if (cat.isEmpty()) {
            cat = "Other";
        }
        if (cat.length() > 30) {
            throw new IllegalArgumentException("Category must be at most 30 characters long");
        }

        try {
            skillRepository.insert(key, display, cat);
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY) {
                throw new IllegalArgumentException("This skill already exists");
            }
            throw e;
        }
        return new Skill(key, display, cat);
    }

    /** A skill that students have or postings ask for cannot be deleted, so no profile loses data. */
    public void deleteSkill(ObjectId adminUserId, String skillName) {
        access.require(adminUserId);

        SkillUsage found = null;
        for (SkillUsage u : usage()) {
            if (u.skill().name().equals(skillName)) {
                found = u;
            }
        }
        if (found == null) {
            throw new IllegalArgumentException("Skill not found");
        }
        if (found.students() > 0 || found.opportunities() > 0) {
            throw new IllegalArgumentException("This skill is used by " + found.students()
                    + " student(s) and " + found.opportunities() + " posting(s), so it cannot be deleted");
        }
        skillRepository.delete(skillName);
    }

    private List<SkillUsage> usage() {
        Map<String, Long> studentCounts = new HashMap<>();
        for (Student s : studentRepository.findAll()) {
            for (SkillEntry e : s.getSkills()) {
                studentCounts.merge(e.name(), 1L, Long::sum);
            }
        }
        Map<String, Long> opportunityCounts = new HashMap<>();
        for (Opportunity o : opportunityRepository.findAll()) {
            for (RequiredSkill r : o.getRequiredSkills()) {
                opportunityCounts.merge(r.name(), 1L, Long::sum);
            }
        }

        List<SkillUsage> rows = new ArrayList<>();
        for (Skill skill : skillRepository.findAll()) { // already sorted by category, then name
            rows.add(new SkillUsage(skill,
                    studentCounts.getOrDefault(skill.name(), 0L),
                    opportunityCounts.getOrDefault(skill.name(), 0L)));
        }
        return rows;
    }
}