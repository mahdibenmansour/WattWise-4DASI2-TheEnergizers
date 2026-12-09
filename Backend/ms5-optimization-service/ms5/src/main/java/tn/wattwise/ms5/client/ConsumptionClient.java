package tn.wattwise.ms5.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** With a URL, Feign calls it directly. Empty URL = look the name up in Eureka. */
@FeignClient(name = "ms2-consumption-service", url = "${wattwise.ms2.url:}")
public interface ConsumptionClient {

    @GetMapping("/internal/households/{householdId}/consumption-summary")
    ConsumptionSummary summary(@PathVariable("householdId") String householdId);
}
