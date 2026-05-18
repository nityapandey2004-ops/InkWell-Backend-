package com.inkwell.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * API Gateway Application
 * Entry point for all client requests
 * Routes requests to appropriate microservices
 * Access all APIs at: http://localhost:8080
 */
@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
        System.out.println("API Gateway started successfully on port 8080");
        System.out.println("All services accessible via Gateway");
    }
}
