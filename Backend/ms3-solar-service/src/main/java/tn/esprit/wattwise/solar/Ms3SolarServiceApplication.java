package tn.esprit.wattwise.solar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableFeignClients
@EnableScheduling
public class Ms3SolarServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(Ms3SolarServiceApplication.class, args);
    }
}
