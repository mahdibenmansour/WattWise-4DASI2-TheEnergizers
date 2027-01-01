package tn.wattwise.ms2.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tn.wattwise.ms2.dto.TariffPlanRequest;
import tn.wattwise.ms2.repository.TariffPlanRepository;
import tn.wattwise.ms2.service.TariffService;

import java.io.InputStream;

/**
 * Saves the official STEG grid at the first start. A plan entered with POST /tariffs is never touched; only the
 * invented example plan of the first versions is ended and replaced.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "wattwise.tariffs.load-official", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class OfficialTariff implements CommandLineRunner {

    public static final String FILE = "tariffs/steg-residential-2022-05.json";
    static final String OLD_EXAMPLE = "Example residential tariff";

    private final TariffPlanRepository plans;
    private final TariffService tariffs;
    private final ObjectMapper mapper;

    @Override
    public void run(String... args) throws Exception {
        if (!plans.findAll().stream().allMatch(p -> p.getName().startsWith(OLD_EXAMPLE))) return;
        try (InputStream json = new ClassPathResource(FILE).getInputStream()) {
            TariffPlanRequest steg = mapper.readValue(json, TariffPlanRequest.class);
            tariffs.create(steg);
            log.info("Tariff plan '{}' saved", steg.name());
        }
    }
}
