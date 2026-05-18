package com.inkwell.comment;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
class CommentServiceApplicationTests {

    @Test
    void contextLoads() {
        // Test to verify application context loads successfully
    }
}
