package com.skillsynch;

import com.mongodb.client.MongoDatabase;
import com.skillsynch.config.MongoConfig;
import org.bson.Document;

/** Run this once to verify Atlas connectivity. */
public class MongoConnectionTest {

    public static void main(String[] args) {
        try {
            MongoDatabase db = MongoConfig.getDatabase();
            Document result = db.runCommand(new Document("ping", 1));
            System.out.println("Connected to Atlas! Ping response: " + result.toJson());
        } catch (Exception e) {
            System.err.println("Connection FAILED: " + e.getMessage());
        } finally {
            MongoConfig.close();
        }
    }
}