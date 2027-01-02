package tn.esprit.wattwise.solar.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** Synchronous call to MS2. The name is looked up in Eureka: no IP address or port here. */
@FeignClient(name = "ms2-consumption-service")
public interface TariffClient {

    @GetMapping("/api/v1/tariffs/current")
    TariffPlan current();
}
