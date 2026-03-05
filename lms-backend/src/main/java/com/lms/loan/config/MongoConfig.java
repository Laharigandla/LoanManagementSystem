package com.lms.loan.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

@Configuration
@EnableMongoAuditing(auditorAwareRef = "auditorProvider")
public class MongoConfig {
    // Removed MongoTransactionManager because local MongoDB is standalone
    // resolved1
}
