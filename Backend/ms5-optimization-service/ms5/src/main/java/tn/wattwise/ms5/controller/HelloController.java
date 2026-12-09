package tn.wattwise.ms5.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Hello")
public class HelloController {

    @Operation(summary = "Checks that MS5 is running")
    @GetMapping("/hello")
    public Map<String, String> hello() {
        return Map.of("service", "ms5-optimization-service", "status", "UP");
    }
}
