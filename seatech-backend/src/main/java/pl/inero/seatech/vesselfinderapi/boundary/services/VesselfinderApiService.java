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
import pl.inero.seatech.imomanagement.blacklist.boundary.services.BlacklistService;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.noa.boundary.services.NoaService;
import pl.inero.seatech.vesselfinderapi.boundary.dto.*;
import pl.inero.seatech.vesselfinderapi.boundary.exceptions.VesselfinderApiException;
import pl.inero.seatech.vesselfinderapi.boundary.mappers.VesselsDTOMapper;
import pl.inero.seatech.vesselfinderapi.config.VesselfinderApiConfig;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static pl.inero.seatech.auth.config.WebClientsConfig.VESSELFINDER_WEB_CLIENT;

@Log
@Service
@RequiredArgsConstructor
public class VesselfinderApiService {
    private static final String API_CREDIT_COST_HEADER = "X-API-CREDIT-COST";
    private static final String API_BALANCE_HEADER = "X-API-BALANCE-NEW";

    private LocalDateTime lastArrival = null;
    private LocalDateTime lastDeparture = null;

    @Qualifier(VESSELFINDER_WEB_CLIENT)
    private final WebClient webClient;
    private final VesselfinderApiConfig config;
    private final VesselsDTOMapper vesselsDTOMapper;
    private final ImoDetailsCachingService imoDetailsCachingService;
    private final NoaService noaService;
    private final BlacklistService blacklistService;

    private static void logCredits(HttpHeaders headers) {
        String cost = headers.getFirst(API_CREDIT_COST_HEADER);
        String balance = headers.getFirst(API_BALANCE_HEADER);

        log.info("Vesselfinder API called. Cost: " + cost + ", balance: " + balance);
    }

    private <T> T validateAndUnwrapResponseEntity(ResponseEntity<T> responseEntity) {
        if (responseEntity == null) {
            log.warning("Vesselfinder API response is null");
            throw new VesselfinderApiException();
        }
        if (config.isLogCredits()) {
            logCredits(responseEntity.getHeaders());
        }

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

    public VesselDetailsDTO getVesselDetails(String imo) {
        if (blacklistService.exists(imo)) {
            throw new VesselfinderApiException(HttpStatus.BAD_REQUEST, "Vessel is blacklisted");
        }

        VesselDetailsDTO cachedVesselDetails = imoDetailsCachingService.getVesselDetails(imo);
        if (cachedVesselDetails != null) {
            return cachedVesselDetails;
        }

        ResponseEntity<String> particularsEntity = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/vessels")
                        .queryParam("userkey", config.getApiKey())
                        .queryParam("extradata", "master")
                        .queryParam("imo", imo)
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> {
                    log.warning("Vesselfinder API " + response.statusCode() + " error for IMO: " + imo);
                    return Mono.error(new VesselfinderApiException());
                })
                .toEntity(String.class)
                .timeout(Duration.ofMillis(config.getTimeout()))
                .block();

        String particularsJson = validateAndUnwrapResponseEntity(particularsEntity);
        List<VesselDTO> particulars = parseResponseBody(particularsJson, new TypeReference<>() {
        });

        if (particulars.size() > 2) {
            log.warning("Unexpected number of vessels for IMO: " + imo);
            throw new VesselfinderApiException();
        }
        if (particulars.isEmpty()) {
            throw new VesselfinderApiException();
        }

        VesselDTO data = particulars.getFirst();
        if (data == null || data.getAisDTO() == null || data.getMasterDTO() == null) {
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
            throw new IllegalArgumentException("Illegal dates: " + from + ", " + to);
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
                        .queryParam("imo_only", "1") // Only return port calls with IMO - undocumented as of 28.05.2025, but mentioned in the email thread with Vesselfinder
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

        if (lastArrival == null) lastArrival = now.minusMinutes(config.getAisPollingIntervalMinutes());
        if (lastDeparture == null) lastDeparture = now.minusMinutes(config.getAisPollingIntervalMinutes());

        // Both times are inclusive - to not have any duplicates, add one second to last times
        LocalDateTime pollArrivalsFrom = lastArrival.plusSeconds(1);
        LocalDateTime pollDeparturesFrom = lastDeparture.plusSeconds(1);

        log.info("Polling Vesselfinder API for port calls: A(" + pollArrivalsFrom + " - " + now + "), D(" + pollDeparturesFrom + " - " + now + ")");
        List<PortCallDTO> arrivalCalls = getPortCalls(pollArrivalsFrom, now, EventType.ARRIVAL);
        List<PortCallDTO> departureCalls = getPortCalls(pollDeparturesFrom, now, EventType.DEPARTURE);

        log.info("Found " + arrivalCalls.size() + " arrivals and " + departureCalls.size() + " departures");
        arrivalCalls.forEach(noaService::handlePortCall);
        departureCalls.forEach(noaService::handlePortCall);

        lastArrival = maxTime(lastArrival, arrivalCalls);
        lastDeparture = maxTime(lastDeparture, departureCalls);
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
