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

    @Value("${vesselfinder.api.anchorage-param}")
    private Anchorage anchorage;

    @Value("${vesselfinder.api.log-credits}")
    private boolean logCredits;

    @Value("${vesselfinder.api.can-send-actual-warning-emails}")
    private boolean canSendActualWarningEmails;

    @Value("${vesselfinder.api.credits-warning-thresholds}")
    private int[] creditsWarningThresholds;

    @Value("${vesselfinder.api.credits-warning-email-addresses}")
    private String[] creditsWarningEmailAddresses;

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
