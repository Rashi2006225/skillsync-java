package com.skillsynch.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.UpdateResult;
import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Offer;
import com.skillsynch.model.OfferStatus;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/** All database work for the "offers" collection. */
public class OfferRepository {

    private final MongoCollection<Document> offers;

    public OfferRepository() {
        offers = MongoConfig.getDatabase().getCollection("offers");
        // One offer per application
        offers.createIndex(Indexes.ascending("applicationId"), new IndexOptions().unique(true));
        offers.createIndex(Indexes.ascending("studentId"));
        offers.createIndex(Indexes.ascending("opportunityId"));
    }

    public Offer insert(Offer offer) {
        Document doc = new Document("applicationId", offer.getApplicationId())
                .append("studentId", offer.getStudentId())
                .append("opportunityId", offer.getOpportunityId())
                .append("joiningDate", offer.getJoiningDate().toString())
                .append("status", offer.getStatus().name())
                .append("createdAt", Date.from(offer.getCreatedAt()));

        offers.insertOne(doc);
        offer.setId(doc.getObjectId("_id"));
        return offer;
    }

    public Optional<Offer> findById(ObjectId id) {
        Document doc = offers.find(Filters.eq("_id", id)).first();
        return Optional.ofNullable(doc).map(OfferRepository::toOffer);
    }

    public List<Offer> findByStudentId(ObjectId studentId) {
        List<Offer> result = new ArrayList<>();
        for (Document doc : offers.find(Filters.eq("studentId", studentId))) {
            result.add(toOffer(doc));
        }
        return result;
    }

    public List<Offer> findByOpportunityIds(Collection<ObjectId> opportunityIds) {
        List<Offer> result = new ArrayList<>();
        for (Document doc : offers.find(Filters.in("opportunityId", opportunityIds))) {
            result.add(toOffer(doc));
        }
        return result;
    }

    /** Changes the status only if the offer is still PENDING. Returns false if it was already answered. */
    public boolean updateStatusIfPending(ObjectId id, OfferStatus newStatus) {
        UpdateResult result = offers.updateOne(
                Filters.and(Filters.eq("_id", id), Filters.eq("status", OfferStatus.PENDING.name())),
                Updates.set("status", newStatus.name()));
        return result.getModifiedCount() == 1;
    }
    /** Offers that still take up a position: PENDING or ACCEPTED. */
    public long countActiveForOpportunity(ObjectId opportunityId) {
        return offers.countDocuments(Filters.and(
                Filters.eq("opportunityId", opportunityId),
                Filters.in("status", List.of(OfferStatus.PENDING.name(), OfferStatus.ACCEPTED.name()))));
    }

    public void delete(ObjectId id) {
        offers.deleteOne(Filters.eq("_id", id));
    }

    private static Offer toOffer(Document doc) {
        Offer o = new Offer();
        o.setId(doc.getObjectId("_id"));
        o.setApplicationId(doc.getObjectId("applicationId"));
        o.setStudentId(doc.getObjectId("studentId"));
        o.setOpportunityId(doc.getObjectId("opportunityId"));
        o.setJoiningDate(LocalDate.parse(doc.getString("joiningDate")));
        o.setStatus(OfferStatus.valueOf(doc.getString("status")));
        o.setCreatedAt(doc.getDate("createdAt").toInstant());
        return o;
    }
    public List<Offer> findAll() {
        List<Offer> result = new ArrayList<>();
        for (Document doc : offers.find()) {
            result.add(toOffer(doc));
        }
        return result;
    }

    public void deleteByStudentId(ObjectId studentId) {
        offers.deleteMany(Filters.eq("studentId", studentId));
    }
}
