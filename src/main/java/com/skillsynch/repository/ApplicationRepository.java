package com.skillsynch.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Application;
import com.skillsynch.model.ApplicationStatus;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/** All database work for the "applications" collection. */
public class ApplicationRepository {

    private final MongoCollection<Document> applications;

    public ApplicationRepository() {
        applications = MongoConfig.getDatabase().getCollection("applications");
        // A student can apply to one opportunity only once
        applications.createIndex(Indexes.ascending("studentId", "opportunityId"),
                new IndexOptions().unique(true));
        applications.createIndex(Indexes.ascending("opportunityId"));
    }

    public Application insert(Application a) {
        Document doc = new Document("studentId", a.getStudentId())
                .append("opportunityId", a.getOpportunityId())
                .append("matchScore", a.getMatchScore())
                .append("status", a.getStatus().name())
                .append("appliedAt", Date.from(a.getAppliedAt()));

        applications.insertOne(doc);
        a.setId(doc.getObjectId("_id"));
        return a;
    }

    public Optional<Application> findById(ObjectId id) {
        Document doc = applications.find(Filters.eq("_id", id)).first();
        return Optional.ofNullable(doc).map(ApplicationRepository::toApplication);
    }

    public boolean exists(ObjectId studentId, ObjectId opportunityId) {
        return applications.countDocuments(Filters.and(
                Filters.eq("studentId", studentId),
                Filters.eq("opportunityId", opportunityId))) > 0;
    }

    public List<Application> findByStudentId(ObjectId studentId) {
        List<Application> result = new ArrayList<>();
        for (Document doc : applications.find(Filters.eq("studentId", studentId))) {
            result.add(toApplication(doc));
        }
        return result;
    }

    public List<Application> findByOpportunityId(ObjectId opportunityId) {
        List<Application> result = new ArrayList<>();
        for (Document doc : applications.find(Filters.eq("opportunityId", opportunityId))) {
            result.add(toApplication(doc));
        }
        return result;
    }

    public void updateStatus(ObjectId id, ApplicationStatus status) {
        applications.updateOne(Filters.eq("_id", id), Updates.set("status", status.name()));
    }

    private static Application toApplication(Document doc) {
        Application a = new Application();
        a.setId(doc.getObjectId("_id"));
        a.setStudentId(doc.getObjectId("studentId"));
        a.setOpportunityId(doc.getObjectId("opportunityId"));
        a.setMatchScore(doc.getDouble("matchScore"));
        a.setStatus(ApplicationStatus.valueOf(doc.getString("status")));
        a.setAppliedAt(doc.getDate("appliedAt").toInstant());
        return a;
    }
    public List<Application> findAll() {
        List<Application> result = new ArrayList<>();
        for (Document doc : applications.find()) {
            result.add(toApplication(doc));
        }
        return result;
    }

    public void deleteByStudentId(ObjectId studentId) {
        applications.deleteMany(Filters.eq("studentId", studentId));
    }
}