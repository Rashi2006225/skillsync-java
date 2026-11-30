package com.skillsynch.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.skillsynch.config.MongoConfig;
import com.skillsynch.model.Role;
import com.skillsynch.model.User;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.Date;
import java.util.Optional;

/** All database work for the "users" collection lives here. */
public class UserRepository {

    private final MongoCollection<Document> users;

    public UserRepository() {
        users = MongoConfig.getDatabase().getCollection("users");
        // Unique index: MongoDB itself refuses a second user with the same email.
        // Safe to call every time - it does nothing if the index already exists.
        users.createIndex(Indexes.ascending("email"), new IndexOptions().unique(true));
    }

    public User insert(User user) {
        Document doc = new Document("email", user.getEmail())
                .append("passwordHash", user.getPasswordHash())
                .append("role", user.getRole().name())
                .append("active", user.isActive())
                .append("createdAt", Date.from(user.getCreatedAt()));

        users.insertOne(doc); // driver adds _id to doc
        user.setId(doc.getObjectId("_id"));
        return user;
    }

    public Optional<User> findByEmail(String email) {
        Document doc = users.find(Filters.eq("email", email)).first();
        return Optional.ofNullable(doc).map(UserRepository::toUser);
    }
    public Optional<User> findById(ObjectId id) {
        Document doc = users.find(Filters.eq("_id", id)).first();
        return Optional.ofNullable(doc).map(UserRepository::toUser);
    }

    private static User toUser(Document doc) {
        User user = new User();
        user.setId(doc.getObjectId("_id"));
        user.setEmail(doc.getString("email"));
        user.setPasswordHash(doc.getString("passwordHash"));
        user.setRole(Role.valueOf(doc.getString("role")));
        user.setActive(doc.getBoolean("active", true));
        user.setCreatedAt(doc.getDate("createdAt").toInstant());
        return user;
    }
    public void delete(ObjectId id) {
        users.deleteOne(Filters.eq("_id", id));
    }
}