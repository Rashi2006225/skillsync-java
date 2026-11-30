package com.skillsynch.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Opportunity;
import com.skillsynch.model.OpportunityStatus;
import com.skillsynch.model.OpportunityType;
import com.skillsynch.model.RequiredSkill;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/** All database work for the "opportunities" collection. Required skills are embedded. */
public class OpportunityRepository {

    private final MongoCollection<Document> opportunities;

    public OpportunityRepository() {
        opportunities = MongoConfig.getDatabase().getCollection("opportunities");
        opportunities.createIndex(Indexes.ascending("companyId"));
        opportunities.createIndex(Indexes.ascending("status"));
    }

    public Opportunity insert(Opportunity o) {
        Document doc = toDocument(o);
        opportunities.insertOne(doc);
        o.setId(doc.getObjectId("_id"));
        return o;
    }

    public Optional<Opportunity> findById(ObjectId id) {
        Document doc = opportunities.find(Filters.eq("_id", id)).first();
        return Optional.ofNullable(doc).map(OpportunityRepository::toOpportunity);
    }

    public List<Opportunity> findByCompanyId(ObjectId companyId) {
        List<Opportunity> result = new ArrayList<>();
        for (Document doc : opportunities.find(Filters.eq("companyId", companyId))) {
            result.add(toOpportunity(doc));
        }
        return result;
    }

    public List<Opportunity> findByStatus(OpportunityStatus status) {
        List<Opportunity> result = new ArrayList<>();
        for (Document doc : opportunities.find(Filters.eq("status", status.name()))) {
            result.add(toOpportunity(doc));
        }
        return result;
    }

    public void updateStatus(ObjectId id, OpportunityStatus status) {
        opportunities.updateOne(Filters.eq("_id", id), Updates.set("status", status.name()));
    }

    private static Document toDocument(Opportunity o) {
        List<Document> skillDocs = new ArrayList<>();
        for (RequiredSkill r : o.getRequiredSkills()) {
            skillDocs.add(new Document("name", r.name())
                    .append("minLevel", r.minLevel())
                    .append("weight", r.weight())
                    .append("mandatory", r.mandatory()));
        }
        return new Document("companyId", o.getCompanyId())
                .append("title", o.getTitle())
                .append("description", o.getDescription())
                .append("positions", o.getPositions())
                .append("minCgpa", o.getMinCgpa())
                .append("allowedBranches", o.getAllowedBranches())
                .append("requiredSkills", skillDocs)
                .append("deadline", o.getDeadline() == null ? null : o.getDeadline().toString())
                .append("status", o.getStatus().name())
                .append("createdAt", Date.from(o.getCreatedAt()));
    }

    private static Opportunity toOpportunity(Document doc) {
        Opportunity o = new Opportunity();
        o.setId(doc.getObjectId("_id"));
        o.setCompanyId(doc.getObjectId("companyId"));
        o.setTitle(doc.getString("title"));
        o.setDescription(doc.getString("description"));
        o.setPositions(doc.getInteger("positions", 1));
        o.setMinCgpa(doc.getDouble("minCgpa"));
        o.setAllowedBranches(doc.getList("allowedBranches", String.class, new ArrayList<>()));

        List<RequiredSkill> skills = new ArrayList<>();
        for (Document d : doc.getList("requiredSkills", Document.class, new ArrayList<>())) {
            skills.add(new RequiredSkill(
                    d.getString("name"),
                    d.getInteger("minLevel", 1),
                    d.getInteger("weight", 1),
                    d.getBoolean("mandatory", false)));
        }
        o.setRequiredSkills(skills);

        String deadline = doc.getString("deadline");
        o.setDeadline(deadline == null ? null : LocalDate.parse(deadline));
        o.setStatus(OpportunityStatus.valueOf(doc.getString("status")));
        o.setCreatedAt(doc.getDate("createdAt").toInstant());
        return o;
    }
    public List<Opportunity> findAll() {
        List<Opportunity> result = new ArrayList<>();
        for (Document doc : opportunities.find()) {
            result.add(toOpportunity(doc));
        }
        return result;
    }
}