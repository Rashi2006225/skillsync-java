package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.SkillEntry;
import com.skillsynch.model.Student;
import com.skillsynch.model.User;
import com.skillsynch.repository.SkillRepository;
import com.skillsynch.repository.UserRepository;
import com.skillsynch.service.StudentService;
import org.bson.types.ObjectId;

public class StudentServiceTest {

    public static void main(String[] args) {
        new SkillRepository().seedDefaults();
        System.out.println("0. Skill list ready");

        User user = new UserRepository().findByEmail("test.student@thapar.edu")
                .orElseThrow(() -> new IllegalStateException(
                        "Run AuthServiceTest first to create the test user"));
        ObjectId userId = user.getId();

        StudentService service = new StudentService();

        try {
            service.createProfile(userId, "Test Student", "102497001", "coe", 2, 8.5);
            System.out.println("1. Profile created");
        } catch (IllegalArgumentException e) {
            System.out.println("1. Profile skipped: " + e.getMessage());
        }

        service.setSkill(userId, "Java", 4);          // capital J on purpose
        service.setSkill(userId, "  MongoDB ", 3);    // extra spaces on purpose
        System.out.println("2. Added java and mongodb");

        try {
            service.setSkill(userId, "foobar", 3);
        } catch (IllegalArgumentException e) {
            System.out.println("3. Unknown skill rejected: " + e.getMessage());
        }

        try {
            service.setSkill(userId, "java", 9);
        } catch (IllegalArgumentException e) {
            System.out.println("4. Bad level rejected: " + e.getMessage());
        }

        service.setSkill(userId, "git", 2);
        service.removeSkill(userId, "git");
        System.out.println("5. Added and removed git");

        Student s = service.getProfile(userId).orElseThrow();
        System.out.println("6. " + s.getName() + " | " + s.getBranch()
                + " | year " + s.getYear() + " | cgpa " + s.getCgpa());
        for (SkillEntry e : s.getSkills()) {
            System.out.println("   - " + e.name() + " (level " + e.level() + ")");
        }

        MongoConfig.close();
    }
}
