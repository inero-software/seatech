package pl.inero.seatech.vesselfinderapi.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import lombok.Getter;

@Getter
@Configuration
public class VesselfinderApiConfig {
    @Value("${vesselfinder.api.base-url}")
    private String baseUrl;

    @Value("${vesselfinder.api.key}")
    private String apiKey;

    @Value("${vesselfinder.api.client-port-locode}")
    private String clientPortLocode;

    @Value("${vesselfinder.api.log-credits}")
    private boolean logCredits;

    @Value("${vesselfinder.api.query-timeout}")
    private int timeout;

    @Value("${vesselfinder.cache.validity}")
    private int cacheValidity;

    @Value("${vesselfinder.cache.max-size}")
    private int cacheMaxSize;

    @Value("${vesselfinder.api.ais-polling-interval-minutes}")
    private int aisPollingIntervalMinutes;

    @Value("${vesselfinder.api.ais-polling}")
    private boolean aisPolling;
}
