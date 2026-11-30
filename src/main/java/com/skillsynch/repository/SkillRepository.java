package com.skillsynch.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Skill;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

/** The master list of skills students can pick from (the "skills" collection). */
public class SkillRepository {

    // { key (lowercase), display name, category }
    private static final String[][] DEFAULTS = {
            {"java", "Java", "Language"},
            {"python", "Python", "Language"},
            {"c", "C", "Language"},
            {"c++", "C++", "Language"},
            {"javascript", "JavaScript", "Language"},
            {"typescript", "TypeScript", "Language"},
            {"go", "Go", "Language"},
            {"sql", "SQL", "Language"},
            {"html", "HTML", "Web"},
            {"css", "CSS", "Web"},
            {"react", "React", "Web"},
            {"nextjs", "Next.js", "Web"},
            {"nodejs", "Node.js", "Web"},
            {"rest api", "REST API", "Web"},
            {"spring boot", "Spring Boot", "Web"},
            {"javafx", "JavaFX", "Web"},
            {"mysql", "MySQL", "Database"},
            {"postgresql", "PostgreSQL", "Database"},
            {"mongodb", "MongoDB", "Database"},
            {"git", "Git", "Tools"},
            {"docker", "Docker", "Tools"},
            {"aws", "AWS", "Tools"},
            {"linux", "Linux", "Tools"},
            {"machine learning", "Machine Learning", "Data & AI"},
            {"data analysis", "Data Analysis", "Data & AI"},
            {"pandas", "Pandas", "Data & AI"},
            {"numpy", "NumPy", "Data & AI"},
            {"tensorflow", "TensorFlow", "Data & AI"},
            {"dsa", "Data Structures & Algorithms", "CS Core"},
            {"oop", "Object-Oriented Programming", "CS Core"},
            {"dbms", "DBMS", "CS Core"},
            {"operating systems", "Operating Systems", "CS Core"},
            {"computer networks", "Computer Networks", "CS Core"}
    };

    private final MongoCollection<Document> skills;

    public SkillRepository() {
        skills = MongoConfig.getDatabase().getCollection("skills");
        skills.createIndex(Indexes.ascending("name"), new IndexOptions().unique(true));
    }

    /** Adds any missing default skills. Safe to run many times - never creates duplicates. */
    public void seedDefaults() {
        for (String[] s : DEFAULTS) {
            skills.updateOne(
                    Filters.eq("name", s[0]),
                    Updates.combine(
                            Updates.setOnInsert("displayName", s[1]),
                            Updates.setOnInsert("category", s[2])),
                    new UpdateOptions().upsert(true));
        }
    }

    public List<Skill> findAll() {
        List<Skill> result = new ArrayList<>();
        for (Document d : skills.find().sort(Sorts.ascending("category", "displayName"))) {
            result.add(new Skill(
                    d.getString("name"),
                    d.getString("displayName"),
                    d.getString("category")));
        }
        return result;
    }

    public boolean exists(String name) {
        return skills.countDocuments(Filters.eq("name", name)) > 0;
    }

    public void insert(String name, String displayName, String category) {
        skills.insertOne(new Document("name", name)
                .append("displayName", displayName)
                .append("category", category));
    }

    public void delete(String name) {
        skills.deleteOne(Filters.eq("name", name));
    }
}