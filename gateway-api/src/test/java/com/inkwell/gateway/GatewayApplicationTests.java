package com.inkwell.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "spring.cloud.gateway.discovery.locator.enabled=false"
})
class GatewayApplicationTests {
    
    @Test
    void contextLoads() {
        // Simple test to verify application context loads successfully
    }
}
