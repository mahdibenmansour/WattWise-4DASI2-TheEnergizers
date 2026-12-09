package tn.esprit.wattwise.household;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false"
})
class Ms1HouseholdServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
