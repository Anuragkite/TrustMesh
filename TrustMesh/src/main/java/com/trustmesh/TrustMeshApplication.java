package com.trustmesh;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootApplication(exclude = {
	    org.springframework.ai.vectorstore.s3.autoconfigure.S3VectorStoreAutoConfiguration.class
	})
@ConfigurationPropertiesScan
@EnableScheduling
public class TrustMeshApplication {

	public static void main(String[] args) {
		SpringApplication.run(TrustMeshApplication.class, args);
	}
	
	@Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

}
