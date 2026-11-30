package com.skillsynch.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.SkillEntry;
import com.skillsynch.model.Student;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** All database work for the "students" collection. Skills are embedded in the student document. */
public class StudentRepository {

    private final MongoCollection<Document> students;

    public StudentRepository() {
        students = MongoConfig.getDatabase().getCollection("students");
        // One student profile per user account
        students.createIndex(Indexes.ascending("userId"), new IndexOptions().unique(true));
    }

    public Student insert(Student student) {
        Document doc = toDocument(student);
        students.insertOne(doc);
        student.setId(doc.getObjectId("_id"));
        return student;
    }

    /** Replaces the stored profile (including the skills list) with this object. */
    public void update(Student student) {
        students.replaceOne(Filters.eq("_id", student.getId()), toDocument(student));
    }

    public Optional<Student> findByUserId(ObjectId userId) {
        Document doc = students.find(Filters.eq("userId", userId)).first();
        return Optional.ofNullable(doc).map(StudentRepository::toStudent);
    }

    public Optional<Student> findById(ObjectId id) {
        Document doc = students.find(Filters.eq("_id", id)).first();
        return Optional.ofNullable(doc).map(StudentRepository::toStudent);
    }

    public void setResume(ObjectId studentId, ObjectId fileId, String fileName) {
        students.updateOne(Filters.eq("_id", studentId), Updates.combine(
                Updates.set("resumeFileId", fileId),
                Updates.set("resumeFileName", fileName)));
    }

    public void clearResume(ObjectId studentId) {
        students.updateOne(Filters.eq("_id", studentId), Updates.combine(
                Updates.unset("resumeFileId"),
                Updates.unset("resumeFileName")));
    }

    private static Document toDocument(Student s) {
        List<Document> skillDocs = new ArrayList<>();
        for (SkillEntry e : s.getSkills()) {
            skillDocs.add(new Document("name", e.name()).append("level", e.level()));
        }
        return new Document("userId", s.getUserId())
                .append("name", s.getName())
                .append("rollNo", s.getRollNo())
                .append("branch", s.getBranch())
                .append("year", s.getYear())
                .append("cgpa", s.getCgpa())
                .append("skills", skillDocs)
                .append("resumeFileId", s.getResumeFileId())
                .append("resumeFileName", s.getResumeFileName());
    }

    private static Student toStudent(Document doc) {
        Student s = new Student();
        s.setId(doc.getObjectId("_id"));
        s.setUserId(doc.getObjectId("userId"));
        s.setName(doc.getString("name"));
        s.setRollNo(doc.getString("rollNo"));
        s.setBranch(doc.getString("branch"));
        s.setYear(doc.getInteger("year", 0));
        s.setCgpa(doc.getDouble("cgpa"));
        s.setResumeFileId(doc.getObjectId("resumeFileId"));
        s.setResumeFileName(doc.getString("resumeFileName"));

        List<SkillEntry> skills = new ArrayList<>();
        for (Document d : doc.getList("skills", Document.class, new ArrayList<>())) {
            skills.add(new SkillEntry(d.getString("name"), d.getInteger("level", 1)));
        }
        s.setSkills(skills);
        return s;
    }
    public List<Student> findAll() {
        List<Student> result = new ArrayList<>();
        for (Document doc : students.find()) {
            result.add(toStudent(doc));
        }
        return result;
    }

    public void delete(ObjectId id) {
        students.deleteOne(Filters.eq("_id", id));
    }
}