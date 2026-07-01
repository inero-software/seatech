package pl.inero.seatech.generator.boundary.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import pl.inero.seatech.auth.control.repositories.UserDataRepository;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.noa.boundary.mappers.BerthNumberGenerator;
import pl.inero.seatech.noa.control.repositories.ShipRepository;
import pl.inero.seatech.noa.entity.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.*;

@Service
@RequiredArgsConstructor
public class NoaGeneratorService {
    private final UserDataRepository userDataRepository;
    private final NameGeneratorService nameGeneratorService;
    private final BerthNumberGenerator berthNumberGenerator;
    private final TimeGeneratorService timeGeneratorService;
    private final ShipRepository shipRepository;

    private final Random rand = new Random();

    private String generateImo(Long seed) {
        Random imoRand = seed == null ? rand : new Random(seed);

        StringBuilder sb = new StringBuilder();
        int checksum = 0;
        for (int i = 0; i < 6; i++) {
            int digit = imoRand.nextInt(0, 10);
            sb.append(digit);
            checksum += digit * (7 - i);
        }
        sb.append(checksum % 10);
        return sb.toString();
    }

    private <T> T randomEntity(JpaRepository<T, ?> repository) {
        long count = repository.count();
        if(count == 0) {
            return null;
        }

        int selected = rand.nextInt(0, (int) count);

        return repository.findAll(
                PageRequest.of(selected, 1)
        ).get().findFirst().orElse(null);
    }

    private <E extends Enum<E>> E randomEnum(int[] distribution, Class<E> clazz) {
        int selected = rand.nextInt(0, Arrays.stream(distribution).sum());
        int enumI = 0;

        for (int i = 0; i < distribution.length; i++) {
            selected -= distribution[i];
            if(selected < 0) {
                enumI = i;
                break;
            }
        }

        return clazz.getEnumConstants()[enumI];
    }

    private NoaState randomNoaState(LocalDateTime eta, LocalDateTime etd) {
        DurationRelation stage = timeGeneratorService.compareTimeToDuration(LocalDateTime.now(), eta, etd);

        // private, auto draft, submitted, cancelled, confirmed, rejected, noticed about departure, verified, completed
        int[] distribution = switch (stage) {
            case DurationRelation.BEFORE -> new int[] {2, 0, 4, 1, 3, 1, 0, 0, 0};
            case DurationRelation.DURING -> new int[] {0, 0, 0, 1, 5, 0, 5, 0, 0};
            case DurationRelation.AFTER  -> new int[] {0, 0, 0, 1, 0, 0, 5, 0, 5};
        };

        return randomEnum(distribution, NoaState.class);
    }

    private String randomCvr() {
        return String.valueOf(rand.nextInt(10000000, 99999999));
    }

    private Ship generateShip(List<ShipType> allShipTypes) {
        float deadweight = rand.nextFloat(1000, 100000);
        float netTonnage = rand.nextFloat(1000, deadweight);
        float grossTonnage = rand.nextFloat(netTonnage, deadweight);
        float length = rand.nextFloat(30, 400);

        var ship = new Ship();
        ship.setImo(generateImo(rand.nextLong(50)));
        ship.setName(nameGeneratorService.vesselName());
        ship.setOwner(nameGeneratorService.companyName());
        ship.setNationalityCode(nameGeneratorService.nationalityCode());
        ship.setCallSign(nameGeneratorService.callSign());
        ship.setDeadweight(BigDecimal.valueOf(deadweight));
        ship.setNetTonnage(BigDecimal.valueOf(netTonnage));
        ship.setGrossTonnage(BigDecimal.valueOf(grossTonnage));
        ship.setLength(BigDecimal.valueOf(length));

        ShipType shipType = allShipTypes.get(rand.nextInt(0, allShipTypes.size()));
        ship.setShipType(shipType);
        if (Objects.equals(shipType.getValue(), ShipType.OTHER)) {
            ship.setShipTypeOther(nameGeneratorService.shipType());
        }

        return shipRepository.findByImo(ship.getImo())
                .orElseGet(() -> shipRepository.save(ship));
    }

    public Noa generateNoa(LocalDateTime from, LocalDateTime to, List<ShipType> allShipTypes, List<CargoOperations> allCargoOperations) {
        UserData issuer = randomEntity(userDataRepository);
        if (issuer == null) return null; // no users to generate for

        Noa noa = new Noa();

        LocalDateTime sentAt = timeGeneratorService.lerp(from, to, rand.nextFloat());
        timeGeneratorService.randomizeOfficeTime(sentAt);

        boolean updated = rand.nextBoolean();
        if (!updated) {
            noa.setSentAt(sentAt);
            noa.setUpdatedAt(sentAt);
        } else {
            LocalDateTime updatedAt = timeGeneratorService.lerp(sentAt, to, rand.nextFloat());
            timeGeneratorService.randomizeOfficeTime(updatedAt);

            noa.setSentAt(sentAt);
            noa.setUpdatedAt(updatedAt);
        }

        LocalDateTime eta = sentAt.plus(Period.ofDays(rand.nextInt(1, 7)));
        timeGeneratorService.randomizeTime(eta);

        LocalDateTime etd = eta.plus(Period.ofDays(rand.nextInt(1, 4)));
        timeGeneratorService.randomizeTime(etd);

        Entry entry = generateEntry(noa, eta, etd, allCargoOperations);
        noa.addAndSetCurrentEntry(entry);
        noa.setBerthNumber(berthNumberGenerator.generate(noa.getEta()));
        noa.getCurrentEntry().setBerthNumber(noa.getBerthNumber());
        noa.getCurrentEntry().setIssuer(issuer);
        noa.setShip(generateShip(allShipTypes));

        return noa;
    }

    private Entry generateEntry(Noa noa, LocalDateTime eta, LocalDateTime etd, List<CargoOperations> allCargoOperations) {
        BigDecimal maxDraftArrival = (BigDecimal.valueOf(rand.nextFloat(3, 10)));
        BigDecimal maxDraftDeparture = (BigDecimal.valueOf(rand.nextFloat(3, 10)));

        Entry entry = new Entry();
        entry.setNoa(noa);
        entry.setEta(eta);
        entry.setEtd(etd);
        entry.setMaxDraftArrival(maxDraftArrival);
        entry.setMaxDraftDeparture(maxDraftDeparture);
        entry.setLastPort(nameGeneratorService.portName());
        entry.setNextPort(nameGeneratorService.portName());
        entry.setPurpose(nameGeneratorService.purpose());
        entry.setRemarks(nameGeneratorService.remarks());
        entry.setCargoOperations(allCargoOperations.get(rand.nextInt(0, allCargoOperations.size())));
        entry.setCargoOperationsNotes(nameGeneratorService.cargoOperationsNotes());
        entry.setState(randomNoaState(eta, etd));
        LocalDateTime now = LocalDateTime.now();

        LocalDateTime aisArrival = timeGeneratorService.randomOffset(eta, 3);
        LocalDateTime aisDeparture = timeGeneratorService.randomOffset(etd, 3);

        if (aisArrival.isAfter(aisDeparture)) {
            LocalDateTime tmp = aisArrival;
            aisArrival = aisDeparture;
            aisDeparture = tmp;
        }

        if (aisArrival.isBefore(now)) {
            entry.setAisArrival(aisArrival);
        }

        if (aisDeparture.isBefore(now)) {
            entry.setAisDeparture(aisDeparture);
        }

        return entry;
    }
}
