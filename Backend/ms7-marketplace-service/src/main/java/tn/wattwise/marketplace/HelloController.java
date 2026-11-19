package tn.wattwise.marketplace;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Schema;

@RestController
@Tag(name = "Marketplace")
public class HelloController {
    @GetMapping("/api/v1/hello")
    @Operation(summary = "Say hello from Marketplace")
    public HelloResponse hello() {
        return new HelloResponse("Hello from Marketplace");
    }

    public record HelloResponse(
            @Schema(example = "Hello from Marketplace") String message) {}
}
