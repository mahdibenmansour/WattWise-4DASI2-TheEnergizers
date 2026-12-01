package tn.esprit.wattwise.outage.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Session 4 check endpoint, shared convention of the team:
 * GET http://localhost:8080/ms6/api/v1/hello goes through the gateway to this method.
 */
@RestController
public class HelloController {

    @GetMapping("/api/v1/hello")
    public String hello() {
        return "Hello from MS6 Power Cut Reporting";
    }
}
