package pl.inero.seatech.vesselfinderapi.boundary.mappers;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import pl.inero.seatech.config.AppProperties;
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

@Component
@RequiredArgsConstructor
public class VesselsDTOMapper {
    private static final Map<ShipType, List<String>> SHIP_TYPE_KEYWORDS = Map.of(
            ShipType.COMMODITY, List.of("cargo", "container", "freight", "bulk", "tanker", "carrier"),
            ShipType.PATROL, List.of("patrol"),
            ShipType.FISHING, List.of("fish"),
            ShipType.WORKBOAT, List.of("utility", "work", "service", "offshore"),
            ShipType.TUGBOAT, List.of("tug", "tow")
    );

    private final VesselfinderApiConfig vesselfinderApiConfig;
    private final AppProperties appProperties;

    @Validated
    public VesselDetailsDTO mapToVesselDetailsDTO(@NotNull VesselDTO apiData) {
        MasterDTO masterDTO = apiData.getMasterDTO();
        AisDTO aisDTO = apiData.getAisDTO();

        ShipType shipType = shipTypeEnumFromText(masterDTO.getType());

        VesselDetailsDTO vesselDetailsDTO = VesselDetailsDTO.builder()
                .imo(String.valueOf(masterDTO.getImo()))
                .vesselName(aisDTO.getName())
                .nationalityCode(masterDTO.getFlag())
                .ownerName(masterDTO.getOwner())
                .maxDraftArrival(masterDTO.getMaxDraft())
                .maxDraftDeparture(masterDTO.getMaxDraft())
                .grossTonnage(BigDecimal.valueOf(masterDTO.getGrossTonnage()))
                .netTonnage(BigDecimal.valueOf(masterDTO.getNetTonnage()))
                .deadweight(BigDecimal.valueOf(masterDTO.getDeadweight()))
                .callSign(aisDTO.getCallsign())
                .nextPort(aisDTO.getDestinationLocode())
                .length(masterDTO.getLength())
                .shipType(shipType)
                .shipTypeOther(masterDTO.getType())
                .build();

        vesselDetailsDTO.setEta(null);
        if(vesselfinderApiConfig.getClientPortLocode().equals(aisDTO.getDestinationLocode())) {
            try {
                LocalDateTime utcLocal = LocalDateTime.parse(aisDTO.getEta(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                ZonedDateTime utcZoned = utcLocal.atZone(ZoneId.of("UTC"));
                ZonedDateTime localZoned = utcZoned.withZoneSameInstant(ZoneId.of(appProperties.getPortTimezoneId()));
                vesselDetailsDTO.setEta(localZoned);
            }
            catch (Exception ignored) {}
        }

        return vesselDetailsDTO;
    }

    private ShipType shipTypeEnumFromText(String type) {
        if (type == null) return ShipType.OTHER;

        type = type.toLowerCase();

        for (Map.Entry<ShipType, List<String>> entry : SHIP_TYPE_KEYWORDS.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (type.contains(keyword)) {
                    return entry.getKey();
                }
            }
        }

        return ShipType.OTHER;
    }
}
