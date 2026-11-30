package com.skillsynch.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Company;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/** All database work for the "companies" collection. */
public class CompanyRepository {

    private final MongoCollection<Document> companies;

    public CompanyRepository() {
        companies = MongoConfig.getDatabase().getCollection("companies");
        // One company profile per user account
        companies.createIndex(Indexes.ascending("userId"), new IndexOptions().unique(true));
    }

    public Company insert(Company company) {
        Document doc = new Document("userId", company.getUserId())
                .append("name", company.getName())
                .append("industry", company.getIndustry())
                .append("website", company.getWebsite())
                .append("description", company.getDescription())
                .append("approved", company.isApproved())
                .append("createdAt", Date.from(company.getCreatedAt()));

        companies.insertOne(doc);
        company.setId(doc.getObjectId("_id"));
        return company;
    }

    public Optional<Company> findById(ObjectId id) {
        Document doc = companies.find(Filters.eq("_id", id)).first();
        return Optional.ofNullable(doc).map(CompanyRepository::toCompany);
    }

    public Optional<Company> findByUserId(ObjectId userId) {
        Document doc = companies.find(Filters.eq("userId", userId)).first();
        return Optional.ofNullable(doc).map(CompanyRepository::toCompany);
    }

    /** Companies waiting for admin approval. */
    public List<Company> findPending() {
        List<Company> result = new ArrayList<>();
        for (Document doc : companies.find(Filters.eq("approved", false))) {
            result.add(toCompany(doc));
        }
        return result;
    }

    public void setApproved(ObjectId id, boolean approved) {
        companies.updateOne(Filters.eq("_id", id), Updates.set("approved", approved));
    }

    /** Changes only the profile text fields; approval and creation date stay untouched. */
    public void updateProfile(ObjectId id, String name, String industry, String website, String description) {
        companies.updateOne(Filters.eq("_id", id), Updates.combine(
                Updates.set("name", name),
                Updates.set("industry", industry),
                Updates.set("website", website),
                Updates.set("description", description)));
    }

    private static Company toCompany(Document doc) {
        Company c = new Company();
        c.setId(doc.getObjectId("_id"));
        c.setUserId(doc.getObjectId("userId"));
        c.setName(doc.getString("name"));
        c.setIndustry(doc.getString("industry"));
        c.setWebsite(doc.getString("website"));
        c.setDescription(doc.getString("description"));
        c.setApproved(doc.getBoolean("approved", false));
        c.setCreatedAt(doc.getDate("createdAt").toInstant());
        return c;
    }
    public List<Company> findAll() {
        List<Company> result = new ArrayList<>();
        for (Document doc : companies.find()) {
            result.add(toCompany(doc));
        }
        return result;
    }
}