package pl.inero.seatech.vesselfinderapi.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import pl.inero.seatech.vesselfinderapi.boundary.services.VesselfinderApiService;

import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
@Log
public class VesselfinderAisPollConfig {
    private final VesselfinderApiService vesselfinderApiService;
    private final VesselfinderApiConfig vesselfinderApiConfig;

    @Scheduled(fixedRateString = "${vesselfinder.api.ais-polling-interval-minutes}", timeUnit = TimeUnit.MINUTES, initialDelayString = "${vesselfinder.api.ais-polling-interval-minutes}")
    void pollAis() {
        if(vesselfinderApiConfig.isAisPolling()) {
            vesselfinderApiService.pollAis();
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    void pollAisOnStartup() {
        if(vesselfinderApiConfig.isAisPolling()) {
            try {
                vesselfinderApiService.pollAis();
            } catch (Exception e) {
                log.log(Level.SEVERE, "Failed to poll AIS data on startup", e);
            }
        }
    }
}
