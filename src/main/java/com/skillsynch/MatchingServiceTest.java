package com.skillsynch;

import com.skillsynch.model.Opportunity;
import com.skillsynch.model.RequiredSkill;
import com.skillsynch.model.SkillEntry;
import com.skillsynch.model.Student;
import com.skillsynch.model.MatchResult;
import com.skillsynch.service.MatchingService;

import java.util.ArrayList;
import java.util.List;

/** No database needed - everything is built in memory. */
public class MatchingServiceTest {

    public static void main(String[] args) {
        MatchingService service = new MatchingService();

        Opportunity job = new Opportunity();
        job.setTitle("Backend Intern");
        job.setMinCgpa(7.0);
        job.setAllowedBranches(List.of("COE", "COPC"));
        job.setRequiredSkills(List.of(
                new RequiredSkill("java", 4, 3, true),      // needs level 4, weight 3, mandatory
                new RequiredSkill("mongodb", 3, 2, false)));// needs level 3, weight 2

        Student asha = student("Asha", "COE", 8.5, new SkillEntry("java", 3), new SkillEntry("mongodb", 3));
        Student bhavya = student("Bhavya", "COE", 7.5, new SkillEntry("mongodb", 3));
        Student chirag = student("Chirag", "ECE", 9.0, new SkillEntry("java", 5), new SkillEntry("mongodb", 5));
        Student dev = student("Dev", "COE", 6.5, new SkillEntry("java", 4), new SkillEntry("mongodb", 3));
        Student esha = student("Esha", "COE", 8.0, new SkillEntry("java", 4), new SkillEntry("mongodb", 2));

        System.out.println("--- Worked example: Asha ---");
        MatchResult r = service.match(asha, job);
        System.out.println("score=" + r.score() + " eligible=" + r.eligible()
                + " matched=" + r.matched() + " partial=" + r.partial() + " missing=" + r.missing());

        System.out.println("--- Ranking for: " + job.getTitle() + " ---");
        for (MatchingService.Candidate c : service.rankStudents(job, List.of(asha, bhavya, chirag, dev, esha))) {
            MatchResult res = c.result();
            System.out.printf("%-8s %5.1f%%  %s%n", c.student().getName(), res.score(),
                    res.eligible() ? "ELIGIBLE" : "NOT ELIGIBLE: " + res.blockers());
        }
    }

    private static Student student(String name, String branch, double cgpa, SkillEntry... skills) {
        Student s = new Student();
        s.setName(name);
        s.setBranch(branch);
        s.setCgpa(cgpa);
        s.setSkills(new ArrayList<>(List.of(skills)));
        return s;
    }
}