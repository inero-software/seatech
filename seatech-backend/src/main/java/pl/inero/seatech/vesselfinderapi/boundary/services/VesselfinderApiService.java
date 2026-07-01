package pl.inero.seatech.vesselfinderapi.boundary.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriBuilder;
import pl.inero.seatech.persistentvariable.boundary.services.PersistentVariablesService;
import pl.inero.seatech.imomanagement.blacklist.boundary.services.BlacklistService;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.noa.boundary.services.NoaService;
import pl.inero.seatech.noa.control.repositories.ShipRepository;
import pl.inero.seatech.noa.entity.Ship;
import pl.inero.seatech.notifications.boundary.services.EmailNotificationService;
import pl.inero.seatech.vesselfinderapi.boundary.dto.*;
import pl.inero.seatech.vesselfinderapi.boundary.exceptions.VesselfinderApiException;
import pl.inero.seatech.vesselfinderapi.boundary.mappers.VesselsDTOMapper;
import pl.inero.seatech.vesselfinderapi.config.VesselfinderApiConfig;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import static pl.inero.seatech.auth.config.WebClientsConfig.VESSELFINDER_WEB_CLIENT;

@Log
@Service
@RequiredArgsConstructor
public class VesselfinderApiService {
    private static final String API_CREDIT_COST_HEADER = "X-API-CREDIT-COST";
    private static final String API_BALANCE_HEADER = "X-API-BALANCE-NEW";

    private static final String LAST_ARRIVAL_KEY = "VesselfinderApiService.lastArrival";
    private static final String LAST_DEPARTURE_KEY = "VesselfinderApiService.lastDeparture";

    private final ShipRepository shipRepository;
    private final EmailNotificationService emailNotificationService;

    @Qualifier(VESSELFINDER_WEB_CLIENT)
    private final WebClient webClient;
    private final VesselfinderApiConfig config;
    private final VesselsDTOMapper vesselsDTOMapper;
    private final ImoDetailsCachingService imoDetailsCachingService;
    private final NoaService noaService;
    private final BlacklistService blacklistService;
    private final PersistentVariablesService persistentVariablesService;

    private static void logCredits(HttpHeaders headers) {
        String cost = headers.getFirst(API_CREDIT_COST_HEADER);
        String balance = headers.getFirst(API_BALANCE_HEADER);

        log.info("Vesselfinder API called. Cost: " + cost + ", balance: " + balance);
    }

    private Integer getCrossedThreshold(String costHeader, String balanceHeader, int[] thresholds) {
        try {
            int cost = Integer.parseInt(costHeader);
            int balance = Integer.parseInt(balanceHeader);
            int previousBalance = balance + cost;

            for (int threshold : thresholds) {
                if (previousBalance >= threshold && balance < threshold) {
                    return threshold;
                }
            }
        } catch (NumberFormatException e) {
            log.warning("Failed to parse Vesselfinder API credits headers: " + e.getMessage());
        }
        return null;
    }

    private void checkCreditsWarning(HttpHeaders headers) {
        String costHeader = headers.getFirst(API_CREDIT_COST_HEADER);
        String balanceHeader = headers.getFirst(API_BALANCE_HEADER);
        int[] thresholds = config.getCreditsWarningThresholds();

        Integer crossedThreshold = getCrossedThreshold(costHeader, balanceHeader, thresholds);
        if (crossedThreshold == null) {
            return;
        }

        if (!config.isCanSendActualWarningEmails()) {
            // Live SeaTech instances which send actual emails will send warnings when they cross a threshold themselves.
            // Crossing a threshold in local development will cause live instances to miss the threshold and no email will be sent.
            // If you see this exception in local development, notify the team about credits threshold crossing.
            new RuntimeException("CRITICAL: Credits threshold crossed in local development. Manually notify the team immediately as production instances will not trigger this warning.").printStackTrace();
        }

        List<String> emailAddresses = List.of(config.getCreditsWarningEmailAddresses());

        log.info("Vesselfinder API credits crossed threshold " + crossedThreshold + ", sending warning email to: " + String.join(", ", emailAddresses));
        if (emailAddresses.isEmpty()) {
            log.warning("No email addresses configured for Vesselfinder API credits warning, skipping email.");
            return;
        }

        String allThresholdsText = Arrays.stream(thresholds)
                .mapToObj(Integer::toString)
                .collect(Collectors.joining(", "));

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        emailNotificationService.sendCreditsWarning(
                emailAddresses,
                config.getClientPortLocode(),
                allThresholdsText,
                balanceHeader,
                DateUtils.formatDate(now, "yyyy-MM-dd HH:mm:ss 'UTC'")
        );
    }

    private <T> T validateAndUnwrapResponseEntity(ResponseEntity<T> responseEntity) {
        if (responseEntity == null) {
            log.warning("Vesselfinder API response is null");
            throw new VesselfinderApiException();
        }
        if (config.isLogCredits()) {
            logCredits(responseEntity.getHeaders());
        }
        checkCreditsWarning(responseEntity.getHeaders());

        T body = responseEntity.getBody();

        if (body == null) {
            log.warning("Vesselfinder API response body is null");
            throw new VesselfinderApiException();
        }

        return body;
    }

    private <T> T parseResponseBody(String responseBody, TypeReference<T> type) {
        try {
            return new ObjectMapper().readValue(responseBody, type);
        } catch (Exception e) {
            log.warning("Unexpected response from Vesselfinder: " + responseBody);
            throw new VesselfinderApiException();
        }
    }

    public VesselDetailsDTO getVesselDetails(String imo, boolean vesselfinderOnly) {
        if (blacklistService.exists(imo)) {
            throw new VesselfinderApiException(HttpStatus.BAD_REQUEST, "vesselfinderapi.vessel.blacklisted");
        }

        if (vesselfinderOnly) {
            // Don't try to fetch any existing ship
            return getVesselDetailsFromVesselfinder(imo);
        }

        Ship existingShip = shipRepository.findByImo(imo).orElse(null);
        if (existingShip == null) {
            return getVesselDetailsFromVesselfinder(imo);
        }

        VesselDetailsDTO fromApi = null;
        try {
            fromApi = getVesselDetailsFromVesselfinder(imo);
        } catch (VesselfinderApiException ignored) {}

        return vesselsDTOMapper.mapToVesselDetailsDTO(existingShip, fromApi);
    }

    private List<VesselDTO> getParticularsFromEndpoint(Function<UriBuilder, URI> uriFunction) {
        ResponseEntity<String> particularsEntity = webClient.get()
                .uri(uriFunction)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> {
                    log.warning("Vesselfinder API " + response.statusCode() + " error when fetching vessel particulars");
                    return Mono.error(new VesselfinderApiException());
                })
                .toEntity(String.class)
                .timeout(Duration.ofMillis(config.getTimeout()))
                .block();

        String particularsJson = validateAndUnwrapResponseEntity(particularsEntity);
        return parseResponseBody(particularsJson, new TypeReference<>() {});
    }

    private VesselDetailsDTO getVesselDetailsFromVesselfinder(String imo) {
        VesselDetailsDTO cachedVesselDetails = imoDetailsCachingService.getVesselDetails(imo);
        if (cachedVesselDetails != null) {
            return cachedVesselDetails;
        }

        List<VesselDTO> particulars = getParticularsFromEndpoint(uriBuilder -> uriBuilder
                .path("/vessels")
                .queryParam("userkey", config.getApiKey())
                .queryParam("extradata", "master")
                .queryParam("imo", imo)
                .build());

        if (particulars.isEmpty()) {
            // Vessels with no AIS data won't be returned by /vessels endpoint, even if they exist in the database and have MASTERDATA.
            // If a vessel is returned from /vessels endpoint, it has both AIS and MASTERDATA.
            // If a vessel is not returned from /vessels endpoint, but it is returned from /masterdata endpoint, it has no AIS but has MASTERDATA.
            particulars = getParticularsFromEndpoint(uriBuilder -> uriBuilder
                    .path("/masterdata")
                    .queryParam("userkey", config.getApiKey())
                    .queryParam("imo", imo)
                    .build());

            if (particulars.isEmpty()) {
                throw new VesselfinderApiException();
            }
        }
        if (particulars.size() > 2) {
            log.warning("Unexpected number of vessels for IMO: " + imo);
            throw new VesselfinderApiException();
        }

        VesselDTO data = particulars.getFirst();
        if (data == null || data.getMasterDTO() == null) {
            log.warning("Unexpected or incomplete vessel data for IMO: " + imo);
            throw new VesselfinderApiException();
        }

        VesselDetailsDTO vesselDetailsDTO = vesselsDTOMapper.mapToVesselDetailsDTO(data);

        imoDetailsCachingService.cacheVesselDetails(imo, vesselDetailsDTO);
        return vesselDetailsDTO;
    }

    /**
     * Dates must be in UTC.
     */
    public List<PortCallDTO> getPortCalls(LocalDateTime from, LocalDateTime to, EventType eventType) {
        if (from == null || to == null || !from.isBefore(to)) {
            throw new IllegalArgumentException("general.illegal.dates");
        }

        String fromStr = DateUtils.formatDate(from, "yyyy-MM-dd HH:mm:ss");
        String toStr = DateUtils.formatDate(to, "yyyy-MM-dd HH:mm:ss");

        ResponseEntity<String> wrappersEntity = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/portcalls")
                        .queryParam("userkey", config.getApiKey())
                        .queryParam("fromdate", fromStr)
                        .queryParam("todate", toStr)
                        .queryParam("event", eventType.toString().toLowerCase())
                        .queryParam("locode", config.getClientPortLocode())
                        .queryParam("anchorage", config.getAnchorage().getApiParamValue())
                        .queryParam("imo_only", 1)
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> {
                    log.warning("Vesselfinder API " + response.statusCode() + " error for port calls: " + fromStr + " - " + toStr);
                    return Mono.error(new VesselfinderApiException());
                })
                .toEntity(String.class)
                .timeout(Duration.ofMillis(config.getTimeout()))
                .block();

        String wrappersJson = validateAndUnwrapResponseEntity(wrappersEntity);
        log.info("PortCall response: " + wrappersJson);
        List<PortCallWrapper> wrappers = parseResponseBody(wrappersJson, new TypeReference<>() {
        });

        return wrappers.stream()
                .map(PortCallWrapper::getPortCall)
                .toList();
    }

    @Transactional
    public void pollAis() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC).withNano(0);

        LocalDateTime lastArrival = persistentVariablesService.getOrDefault(LAST_ARRIVAL_KEY, LocalDateTime.class, now.minusMinutes(config.getAisPollingIntervalMinutes()));
        LocalDateTime lastDeparture = persistentVariablesService.getOrDefault(LAST_DEPARTURE_KEY, LocalDateTime.class, now.minusMinutes(config.getAisPollingIntervalMinutes()));

        // Both times are inclusive - to not have any duplicates, add one second to last times
        LocalDateTime pollArrivalsFrom = lastArrival.plusSeconds(1);
        LocalDateTime pollDeparturesFrom = lastDeparture.plusSeconds(1);

        log.info("Polling Vesselfinder API for port calls: A(" + pollArrivalsFrom + " - " + now + "), D(" + pollDeparturesFrom + " - " + now + ")");
        List<PortCallDTO> arrivalCalls = getPortCalls(pollArrivalsFrom, now, EventType.ARRIVAL);
        List<PortCallDTO> departureCalls = getPortCalls(pollDeparturesFrom, now, EventType.DEPARTURE);

        log.info("Found " + arrivalCalls.size() + " arrivals and " + departureCalls.size() + " departures");
        arrivalCalls.forEach(noaService::handlePortCall);
        departureCalls.forEach(noaService::handlePortCall);

        persistentVariablesService.save(LAST_ARRIVAL_KEY, maxTime(lastArrival, arrivalCalls));
        persistentVariablesService.save(LAST_DEPARTURE_KEY, maxTime(lastDeparture, departureCalls));
    }

    private LocalDateTime maxTime(LocalDateTime current, List<PortCallDTO> calls) {
        LocalDateTime result = current;

        for (PortCallDTO call : calls) {
            LocalDateTime time = DateUtils.stringToLocalDateTime(call.getTimestamp(), "yyyy-MM-dd HH:mm:ss 'UTC'");
            if (result != null && result.isBefore(time)) {
                result = time;
            }
        }

        return result;
    }
}
