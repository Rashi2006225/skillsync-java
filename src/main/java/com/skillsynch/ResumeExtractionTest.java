package com.skillsynch;

import com.skillsynch.model.Skill;
import com.skillsynch.service.SkillExtractor;

import java.util.List;

/** No database needed. Runs the skill finder on a made-up resume. */
public class ResumeExtractionTest {

    public static void main(String[] args) {
        String resume = """
                ANITA SHARMA
                Skills: Java, Python, C/C++, JavaScript, React.js, Node.js, MongoDB, MySQL, Git, GitHub
                Projects
                Placement Portal - built REST APIs with Node.js and MongoDB, deployed with Docker on AWS.
                Used Java and OOP concepts, plus data structures and algorithms for ranking.
                Library App - Java, Java, Java GUI with MySQL.
                Interests: I like to go hiking and go for a run. Plan C is to travel.
                Coursework: DBMS, Operating Systems, Computer Networks
                """;

        List<Skill> master = List.of(
                new Skill("java", "Java", "Language"), new Skill("python", "Python", "Language"),
                new Skill("c", "C", "Language"), new Skill("c++", "C++", "Language"),
                new Skill("go", "Go", "Language"), new Skill("javascript", "JavaScript", "Language"),
                new Skill("sql", "SQL", "Language"), new Skill("react", "React", "Web"),
                new Skill("nodejs", "Node.js", "Web"), new Skill("rest api", "REST API", "Web"),
                new Skill("mysql", "MySQL", "Database"), new Skill("mongodb", "MongoDB", "Database"),
                new Skill("git", "Git", "Tools"), new Skill("docker", "Docker", "Tools"),
                new Skill("aws", "AWS", "Tools"), new Skill("dsa", "Data Structures & Algorithms", "CS Core"),
                new Skill("oop", "Object-Oriented Programming", "CS Core"), new Skill("dbms", "DBMS", "CS Core"),
                new Skill("operating systems", "Operating Systems", "CS Core"),
                new Skill("computer networks", "Computer Networks", "CS Core"));

        List<SkillExtractor.SuggestedSkill> found = new SkillExtractor().extract(resume, master);

        System.out.println("Found " + found.size() + " skills:");
        for (SkillExtractor.SuggestedSkill s : found) {
            System.out.printf("  %-30s mentions=%d  suggested level=%d%n", s.displayName(), s.mentions(), s.suggestedLevel());
        }
        System.out.println("Not found (correct): Go, SQL");
    }
}
