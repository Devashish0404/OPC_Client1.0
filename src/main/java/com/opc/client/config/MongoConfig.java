package com.opc.client.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MongoConfig {
    
    @Value("${spring.data.mongodb.uri:mongodb://localhost:27017/icontrolify}")
    private String mongoUri;
    
    @Value("${spring.data.mongodb.database:icontrolify}")
    private String databaseName;
    
    @Bean
    public MongoClient mongoClient() {
        return MongoClients.create(mongoUri);
    }
    
    @Bean
    public MongoDatabase mongoDatabase() {
        return mongoClient().getDatabase(databaseName);
    }
}