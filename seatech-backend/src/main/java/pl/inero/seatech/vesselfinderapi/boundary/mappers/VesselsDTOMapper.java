package pl.inero.seatech.vesselfinderapi.boundary.mappers;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.noa.control.repositories.ShipTypeRepository;
import pl.inero.seatech.noa.entity.Ship;
import pl.inero.seatech.noa.entity.ShipType;
import pl.inero.seatech.vesselfinderapi.boundary.dto.AisDTO;
import pl.inero.seatech.vesselfinderapi.boundary.dto.VesselDTO;
import pl.inero.seatech.vesselfinderapi.boundary.dto.MasterDTO;
import pl.inero.seatech.vesselfinderapi.boundary.dto.VesselDetailsDTO;
import pl.inero.seatech.vesselfinderapi.config.VesselfinderApiConfig;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Log
@Component
@RequiredArgsConstructor
public class VesselsDTOMapper {
    private static final Map<String, List<String>> SHIP_TYPE_KEYWORDS = Map.of(
            "COMMODITY", List.of("cargo", "container", "freight", "bulk", "tanker", "carrier"),
            "PATROL", List.of("patrol"),
            "FISHING", List.of("fish"),
            "WORKBOAT", List.of("utility", "work", "service", "offshore"),
            "TUGBOAT", List.of("tug", "tow")
    );

    private final VesselfinderApiConfig vesselfinderApiConfig;
    private final AppProperties appProperties;
    private final ShipTypeRepository shipTypeRepository;

    private void trySetEta(VesselDetailsDTO vesselDetailsDTO, AisDTO aisDTO) {
        try {
            LocalDateTime utcLocal = LocalDateTime.parse(aisDTO.getEta(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            ZonedDateTime utcZoned = utcLocal.atZone(ZoneId.of("UTC"));
            ZonedDateTime localZoned = utcZoned.withZoneSameInstant(ZoneId.of(appProperties.getPortTimezoneId()));
            vesselDetailsDTO.setEta(localZoned);
        }
        catch (Exception ignored) {}

    }

    @Validated
    public VesselDetailsDTO mapToVesselDetailsDTO(@NotNull VesselDTO apiData) {
        MasterDTO masterDTO = apiData.getMasterDTO();
        AisDTO aisDTO = apiData.getAisDTO();

        ShipType shipType = findMatchingShipType(masterDTO.getType());

        String destLocode = SafeAccess.getOrNull(aisDTO, AisDTO::getDestinationLocode);
        VesselDetailsDTO vesselDetailsDTO = VesselDetailsDTO.builder()
                .imo(String.valueOf(masterDTO.getImo()))
                .vesselName(masterDTO.getName())
                .nationalityCode(masterDTO.getFlag())
                .ownerName(masterDTO.getOwner())
                .maxDraftArrival(masterDTO.getMaxDraft())
                .maxDraftDeparture(masterDTO.getMaxDraft())
                .grossTonnage(masterDTO.getGrossTonnage() == null ? null : BigDecimal.valueOf(masterDTO.getGrossTonnage()))
                .netTonnage(masterDTO.getNetTonnage() == null ? null : BigDecimal.valueOf(masterDTO.getNetTonnage()))
                .deadweight(masterDTO.getDeadweight() == null ? null : BigDecimal.valueOf(masterDTO.getDeadweight()))
                .callSign(SafeAccess.getOrNull(aisDTO, AisDTO::getCallsign))
                .nextPort(destLocode)
                .length(masterDTO.getLength())
                .shipType(shipType.getValue())
                .shipTypeOther(masterDTO.getType())
                .build();

        vesselDetailsDTO.setEta(null);
        if(vesselfinderApiConfig.getClientPortLocode().equals(destLocode)) {
            trySetEta(vesselDetailsDTO, aisDTO);
        }

        return vesselDetailsDTO;
    }

    private ShipType getOtherShipType(List<ShipType> allShipTypes) {
        ShipType other = allShipTypes.stream()
                .filter(st -> st.getValue().equals(ShipType.OTHER))
                .findFirst()
                .orElse(null);

        if (other == null) {
            log.warning("ShipType OTHER not found in database.");
            throw new IllegalStateException("ShipType OTHER not found in database.");
        }

        return other;
    }

    private Map<ShipType, List<String>> getRelevantShipTypeKeywords(List<ShipType> allShipTypes) {
        return SHIP_TYPE_KEYWORDS.entrySet().stream()
                .map(entry -> {
                    ShipType shipType = allShipTypes.stream()
                            .filter(st -> st.getValue().equals(entry.getKey()))
                            .findFirst()
                            .orElse(null);

                    return shipType == null ? null : Map.entry(shipType, entry.getValue());
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private ShipType findMatchingShipType(String type) {
        List<ShipType> allShipTypes = shipTypeRepository.findAll();
        ShipType otherShipType = getOtherShipType(allShipTypes);

        if (type == null) return otherShipType;

        type = type.toLowerCase();

        for (Map.Entry<ShipType, List<String>> entry : getRelevantShipTypeKeywords(allShipTypes).entrySet()) {
            for (String keyword : entry.getValue()) {
                if (type.contains(keyword)) {
                    return entry.getKey();
                }
            }
        }

        return shipTypeRepository.findByValue(ShipType.OTHER);
    }

    private<T> T getOrFallback(T fromShip, VesselDetailsDTO backup, Function<VesselDetailsDTO, T> getter) {
        return fromShip != null ? fromShip : SafeAccess.getOrNull(backup, getter);
    }

    /**
     * @param ship Existing ship (not null)
     * @param backup Backup data from Vesselfinder API to fill other fields, can be null
     * @return VesselDetailsDTO based on ship with some fields filled from backup if available
     */
    public VesselDetailsDTO mapToVesselDetailsDTO(Ship ship, VesselDetailsDTO backup) {
        String shipType = ship.getShipType() != null ?
                ship.getShipType().getValue() :
                SafeAccess.getOrNull(backup, VesselDetailsDTO::getShipType);

        return VesselDetailsDTO.builder()
                .imo(getOrFallback(ship.getImo(), backup, VesselDetailsDTO::getImo))
                .vesselName(getOrFallback(ship.getName(), backup, VesselDetailsDTO::getVesselName))
                .nationalityCode(getOrFallback(ship.getNationalityCode(), backup, VesselDetailsDTO::getNationalityCode))
                .ownerName(getOrFallback(ship.getOwner(), backup, VesselDetailsDTO::getOwnerName))
                .grossTonnage(getOrFallback(ship.getGrossTonnage(), backup, VesselDetailsDTO::getGrossTonnage))
                .netTonnage(getOrFallback(ship.getNetTonnage(), backup, VesselDetailsDTO::getNetTonnage))
                .deadweight(getOrFallback(ship.getDeadweight(), backup, VesselDetailsDTO::getDeadweight))
                .callSign(getOrFallback(ship.getCallSign(), backup, VesselDetailsDTO::getCallSign))
                .length(getOrFallback(ship.getLength(), backup, VesselDetailsDTO::getLength))
                .shipTypeOther(getOrFallback(ship.getShipTypeOther(), backup, VesselDetailsDTO::getShipTypeOther))
                .maxDraftArrival(SafeAccess.getOrNull(backup, VesselDetailsDTO::getMaxDraftArrival))
                .maxDraftDeparture(SafeAccess.getOrNull(backup, VesselDetailsDTO::getMaxDraftDeparture))
                .nextPort(SafeAccess.getOrNull(backup, VesselDetailsDTO::getNextPort))
                .eta(SafeAccess.getOrNull(backup, VesselDetailsDTO::getEta))
                .shipType(shipType)
                .build();
    }
}
