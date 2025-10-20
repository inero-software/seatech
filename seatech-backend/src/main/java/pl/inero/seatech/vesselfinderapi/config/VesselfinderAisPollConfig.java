package pl.inero.seatech.vesselfinderapi.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import pl.inero.seatech.vesselfinderapi.boundary.services.VesselfinderApiService;

import java.util.concurrent.TimeUnit;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class VesselfinderAisPollConfig {
    private final VesselfinderApiService vesselfinderApiService;
    private final VesselfinderApiConfig vesselfinderApiConfig;

    @Scheduled(fixedRateString = "${vesselfinder.api.ais-polling-interval-minutes}", timeUnit = TimeUnit.MINUTES, initialDelayString = "${vesselfinder.api.ais-polling-interval-minutes}")
    void pollAis() {
        if(vesselfinderApiConfig.isAisPolling()) {
            vesselfinderApiService.pollAis();
        }
    }
}
