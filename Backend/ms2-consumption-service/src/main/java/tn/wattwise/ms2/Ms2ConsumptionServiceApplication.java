package tn.wattwise.ms2;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableDiscoveryClient
@EnableScheduling
public class Ms2ConsumptionServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(Ms2ConsumptionServiceApplication.class, args);
    }
}