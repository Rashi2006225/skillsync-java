package com.skillsynch.repository;

import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSBuckets;
import com.mongodb.client.gridfs.model.GridFSUploadOptions;
import com.skillsynch.config.MongoConfig;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Stores resume files inside MongoDB (GridFS), in the bucket "resumes". */
public class ResumeFileRepository {

    private final GridFSBucket bucket = GridFSBuckets.create(MongoConfig.getDatabase(), "resumes");

    public ObjectId store(String fileName, Path file, ObjectId studentId) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return bucket.uploadFromStream(fileName, in,
                    new GridFSUploadOptions().metadata(new Document("studentId", studentId)));
        }
    }

    public void copyTo(ObjectId fileId, Path target) throws IOException {
        try (OutputStream out = Files.newOutputStream(target)) {
            bucket.downloadToStream(fileId, out);
        }
    }

    /** Deletes a file and ignores the error if it is already gone. */
    public void deleteQuietly(ObjectId fileId) {
        try {
            bucket.delete(fileId);
        } catch (RuntimeException ignored) {
            // the file was already removed - nothing to do
        }
    }
}