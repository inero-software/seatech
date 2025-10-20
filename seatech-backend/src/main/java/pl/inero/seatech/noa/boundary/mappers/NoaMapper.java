package pl.inero.seatech.noa.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.noa.boundary.controllers.dto.*;
import pl.inero.seatech.noa.boundary.services.ShipService;
import pl.inero.seatech.noa.entity.*;
import pl.inero.seatech.pricecalc.boundary.services.PriceCalculationService;
import pl.inero.seatech.quay.entity.Quay;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@RequiredArgsConstructor
@Validated
public class NoaMapper extends UniformDTOEntityMapper<Noa, NoaDTO, NoaMapper.NoaMappingContext> {
    private final ShipService shipService;
    private final EntryMapper entryMapper;
    private final ShipMapper shipMapper;
    private final AppProperties appProperties;
    private final BerthNumberGenerator berthNumberGenerator;

    public record NoaMappingContext(UserData issuer) {
    }

    @Override
    protected NoaDTO mapToDTO(Noa entity, NoaMappingContext unused) {
        Ship ship = entity.getShip();
        Entry firstEntry = entity.getEntries().stream().findFirst().orElse(null);

        List<EntryDTO> entries = entity.getEntries().stream()
                .map(entry -> entryMapper.mapToDTO(
                        entry,
                        new EntryMapper.EntryMappingContext(appProperties.getPortTimezoneId(), entry.getIssuer(), ship)
                ))
                .sorted(Comparator.comparing(EntryDTO::getEta))
                .toList();

        return NoaDTO.builder()
                .ship(shipMapper.mapToDTO(ship))
                .bid(entity.getBid())
                .updatedAt(entity.getUpdatedAt())
                .entries(entries)
                .berthNumber(entity.getBerthNumber())
                .multipleEntry(entity.isMultipleEntry())
                .companyName(SafeAccess.getOrNull(firstEntry, e -> e.getIssuerCompany().getName()))
                .build();
    }

    @Override
    public Noa mapToEntity(NoaDTO dto, NoaMappingContext context) {
        LocalDateTime now = LocalDateTime.now();
        Ship ship = shipService.getOrCreate(dto.getShip());
        List<Entry> entries = new ArrayList<>(
                entryMapper.mapToEntityList(
                        dto.getEntries(),
                        new EntryMapper.EntryMappingContext(appProperties.getPortTimezoneId(), context.issuer(), ship)
                )
        );

        entries.sort(Comparator.comparing(Entry::getEta));
        LocalDateTime firstEta = entries.getFirst().getEta();
        String noaBerthNumber = berthNumberGenerator.generate(firstEta);

        setEntriesBerthNumber(entries, noaBerthNumber);

        Noa noa = new Noa();
        noa.setShip(ship);
        noa.setBerthNumber(noaBerthNumber);
        noa.setSentAt(now);
        noa.setUpdatedAt(now);
        noa.addEntries(entries);
        noa.setMultipleEntry(dto.isMultipleEntry());
        noa.setCurrentEntry(entries.getFirst());
        entries.forEach(entry -> entry.setNoa(noa));
        return noa;
    }

    private static void setEntriesBerthNumber(List<Entry> entries, String noaBerthNumber) {
        AtomicInteger index = new AtomicInteger(1);
        entries.forEach(entry -> entry.setBerthNumber(noaBerthNumber + "/" + index.getAndIncrement()));
    }

    public NoasWrapper mapToNoasWrapper(List<Noa> noas, Long count) {
        return new NoasWrapper(count, noas.stream().map(this::mapToDTO).toList());
    }

    public List<NoaDTO> mapToOccupancyDTOList(List<Noa> noas) {
        return noas.stream()
                .map(this::mapToOccupancyDTO)
                .toList();
    }

    private NoaDTO mapToOccupancyDTO(Noa noa) {
        return NoaDTO.builder()
                .entries(noa.getEntries().stream()
                    .map(e -> EntryDTO.builder()
                        .bollardFrom(e.getBollardFrom())
                        .bollardTo(e.getBollardTo())
                        .quayBid(SafeAccess.getOrNull(e.getQuay(), Quay::getBid))
                        .build())
                    .toList()
                )
                .build();
    }
}
