package com.campusitsupport.config;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

import java.util.concurrent.TimeUnit;

/** Owns one MongoDB client for the lifetime of the desktop application. */
public final class MongoConfig implements AutoCloseable {
    public static final String DATABASE_NAME = "campus_it_support";
    private final MongoClient client;

    private MongoConfig(MongoClient client) {
        this.client = client;
    }

    public static MongoConfig connect() {
        String uri = System.getenv("MONGODB_URI");
        if (uri == null || uri.isBlank()) {
            throw new IllegalStateException("Set MONGODB_URI in the terminal before launching CampusIT.");
        }
        MongoClient client = null;
        try {
            MongoClientSettings settings = MongoClientSettings.builder()
                    .applyConnectionString(new ConnectionString(uri.trim()))
                    .applyToClusterSettings(b -> b.serverSelectionTimeout(8, TimeUnit.SECONDS))
                    .applyToSocketSettings(b -> b.connectTimeout(8, TimeUnit.SECONDS)
                            .readTimeout(12, TimeUnit.SECONDS))
                    .build();
            client = MongoClients.create(settings);
            client.getDatabase(DATABASE_NAME).runCommand(new Document("ping", 1));
            return new MongoConfig(client);
        } catch (RuntimeException ex) {
            if (client != null) client.close();
            // Do not expose credentials from a connection-string parsing error.
            throw new IllegalStateException("MongoDB connection failed (" + ex.getClass().getSimpleName()
                    + "). Check the URI, database user, IP access list and network.");
        }
    }

    public MongoDatabase database() {
        return client.getDatabase(DATABASE_NAME);
    }

    @Override
    public void close() {
        client.close();
    }
}
