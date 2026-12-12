package tn.esprit.wattwise.outage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point of MS6 Power Cut Reporting.
 * Starts the web server on port 8086, connects to MongoDB and RabbitMQ and registers in Eureka
 * (the Eureka client is enabled just by having the dependency on the classpath).
 * @EnableScheduling turns on the @Scheduled outbox relay that publishes events.
 */
@SpringBootApplication
@EnableScheduling
public class OutageServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OutageServiceApplication.class, args);
    }
}
