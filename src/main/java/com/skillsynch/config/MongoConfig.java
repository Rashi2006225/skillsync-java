package com.skillsynch.config;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.ServerApi;
import com.mongodb.ServerApiVersion;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Single shared MongoClient for the whole app.
 * MongoClient is thread-safe and manages its own connection pool,
 * so we create it ONCE (unlike JDBC where each query opened a Connection).
 */
public final class MongoConfig {

    private static final String DB_NAME = "skillsynch";
    private static final String FILE_NAME = "mongo-credentials.properties";

    private static MongoClient client;

    private MongoConfig() {
    }

    public static synchronized MongoDatabase getDatabase() {
        if (client == null) {
            ConnectionString uri = new ConnectionString(loadUri());

            MongoClientSettings settings = MongoClientSettings.builder()
                    .applyConnectionString(uri)
                    .serverApi(ServerApi.builder()
                            .version(ServerApiVersion.V1)
                            .build())
                    .build();

            client = MongoClients.create(settings);
        }
        return client.getDatabase(DB_NAME);
    }

    public static synchronized void close() {
        if (client != null) {
            client.close();
            client = null;
        }
    }

    /**
     * Where the connection string is looked for, in this order:
     * 1) MONGODB_URI environment variable
     * 2) mongo-credentials.properties in the folder the app is started from (use this with the .jar)
     * 3) mongo-credentials.properties inside the project (use this when running from IntelliJ)
     */
    private static String loadUri() {

        String fromEnv = System.getenv("MONGODB_URI");
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.trim();
        }

        Path local = Path.of(FILE_NAME);
        if (Files.exists(local)) {
            try (InputStream in = Files.newInputStream(local)) {
                String uri = readUri(in);
                if (uri != null) {
                    return uri;
                }
            } catch (IOException e) {
                throw new IllegalStateException("Could not read " + local.toAbsolutePath(), e);
            }
        }

        try (InputStream in = MongoConfig.class.getResourceAsStream("/" + FILE_NAME)) {
            if (in != null) {
                String uri = readUri(in);
                if (uri != null) {
                    return uri;
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + FILE_NAME, e);
        }

        throw new IllegalStateException(
                "MongoDB URI not found. Set the MONGODB_URI environment variable, "
                        + "or put a " + FILE_NAME + " file in the folder where you start the app.");
    }

    private static String readUri(InputStream in) throws IOException {
        Properties props = new Properties();
        props.load(in);

        String uri = props.getProperty("mongodb.uri");
        return (uri == null || uri.isBlank()) ? null : uri.trim();
    }
}