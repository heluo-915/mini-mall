package com.example.minimall;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(properties="app.order.expiration.enabled=false")
class MiniMallApplicationTests {

    @Test
    void contextLoads() {
    }

}
