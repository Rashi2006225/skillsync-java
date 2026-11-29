package com.skillsynch.service;

import com.skillsynch.model.MatchResult;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.RequiredSkill;
import com.skillsynch.model.SkillEntry;
import com.skillsynch.model.Student;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure logic, no database. Score for one required skill:
 *     weight x min(studentLevel / requiredLevel, 1)
 * Final score = (sum of earned) / (sum of weights) x 100
 */
public class MatchingService {

    public record Candidate(Student student, MatchResult result) {
    }

    public record Recommendation(Opportunity opportunity, MatchResult result) {
    }

    public MatchResult match(Student student, Opportunity opp) {
        Map<String, Integer> have = new HashMap<>();
        for (SkillEntry e : student.getSkills()) {
            have.put(e.name(), e.level());
        }

        List<String> matched = new ArrayList<>();
        List<String> partial = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        List<String> blockers = new ArrayList<>();

        if (student.getCgpa() < opp.getMinCgpa()) {
            blockers.add("CGPA " + student.getCgpa() + " is below the minimum " + opp.getMinCgpa());
        }
        if (!opp.getAllowedBranches().isEmpty()
                && opp.getAllowedBranches().stream().noneMatch(b -> b.equalsIgnoreCase(student.getBranch()))) {
            blockers.add("Branch " + student.getBranch() + " is not eligible");
        }

        double earned = 0;
        double total = 0;

        for (RequiredSkill req : opp.getRequiredSkills()) {
            int needed = Math.max(req.minLevel(), 1);
            int weight = Math.max(req.weight(), 1);
            int level = have.getOrDefault(req.name(), 0);

            total += weight;
            earned += weight * Math.min((double) level / needed, 1.0);

            if (level >= needed) {
                matched.add(req.name());
            } else if (level > 0) {
                partial.add(req.name());
            } else {
                missing.add(req.name());
                if (req.mandatory()) {
                    blockers.add("Missing mandatory skill: " + req.name());
                }
            }
        }

        double score = total == 0 ? 100.0 : Math.round(earned / total * 1000.0) / 10.0; // 1 decimal
        return new MatchResult(score, blockers.isEmpty(), matched, partial, missing, blockers);
    }

    /** For a company: best candidates first. Eligible ones come before ineligible ones. */
    public List<Candidate> rankStudents(Opportunity opp, List<Student> students) {
        List<Candidate> list = new ArrayList<>();
        for (Student s : students) {
            list.add(new Candidate(s, match(s, opp)));
        }
        list.sort((a, b) -> {
            if (a.result().eligible() != b.result().eligible()) {
                return a.result().eligible() ? -1 : 1;
            }
            int byScore = Double.compare(b.result().score(), a.result().score());
            if (byScore != 0) {
                return byScore;
            }
            return Double.compare(b.student().getCgpa(), a.student().getCgpa()); // tie-break: CGPA
        });
        return list;
    }

    /** For a student: best opportunities first. Eligible ones come before ineligible ones. */
    public List<Recommendation> rankOpportunities(Student student, List<Opportunity> opportunities) {
        List<Recommendation> list = new ArrayList<>();
        for (Opportunity o : opportunities) {
            list.add(new Recommendation(o, match(student, o)));
        }
        list.sort((a, b) -> {
            if (a.result().eligible() != b.result().eligible()) {
                return a.result().eligible() ? -1 : 1;
            }
            return Double.compare(b.result().score(), a.result().score());
        });
        return list;
    }
}