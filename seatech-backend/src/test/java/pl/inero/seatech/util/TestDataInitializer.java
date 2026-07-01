package pl.inero.seatech.util;

import lombok.RequiredArgsConstructor;
import org.keycloak.common.util.MultivaluedHashMap;
import org.springframework.stereotype.Component;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.auth.boundary.controllers.dto.KeycloakUserDTO;
import pl.inero.seatech.auth.control.repositories.UserDataRepository;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.company.control.repositories.CompanyRepository;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.control.repositories.UnitRepository;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.Unit;
import pl.inero.seatech.noa.boundary.controllers.dto.EntryDTO;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaDTO;
import pl.inero.seatech.noa.boundary.controllers.dto.ShipDTO;
import pl.inero.seatech.noa.control.repositories.CargoOperationsRepository;
import pl.inero.seatech.noa.control.repositories.ProvisionRepository;
import pl.inero.seatech.noa.control.repositories.ShipRepository;
import pl.inero.seatech.noa.control.repositories.ShipTypeRepository;
import pl.inero.seatech.noa.entity.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TestDataInitializer {

    private final UserDataRepository userDataRepository;
    private final CompanyRepository companyRepository;
    private final ProvisionRepository provisionRepository;
    private final CostTypeRepository costTypeRepository;
    private final ShipRepository shipRepository;
    private final AuthContext authContext;
    private final UnitRepository unitRepository;
    private final CargoOperationsRepository cargoOperationsRepository;
    private final ShipTypeRepository shipTypeRepository;

    public static List<NoaDTO> initializeNoaDtos(List<CargoOperations> allCargoOperations, List<ShipType> allShipTypes) {
        ZonedDateTime now = ZonedDateTime.now().withNano(0);

        return List.of(
                createNoaDTO("1234567", "vessel1", "PL", "sign1", "owner1", now.plusDays(1), now.plusDays(2),
                        allCargoOperations.get(0), "start1", "remarks1", NoaState.SUBMITTED, allShipTypes.get(0)),
                createNoaDTO("7654321", "vessel2", "DE", "sign2", "owner2", now.plusDays(10), now.plusDays(12),
                        allCargoOperations.get(1), "start2", "remarks2", NoaState.PRIVATE, allShipTypes.get(1)),
                createNoaDTO("2345678", "different name", "DE", "sign3", "different owner", now.plusDays(20), now.plusDays(22),
                        allCargoOperations.get(2), "different start", "different remarks", NoaState.SUBMITTED, allShipTypes.get(2))
        );
    }

    private static NoaDTO createNoaDTO(String imo, String vesselName, String nationalityCode, String callSign, String ownerName,
                                       ZonedDateTime eta, ZonedDateTime etd, CargoOperations cargoOperations,
                                       String cargoOperationsNotes, String remarks, NoaState state, ShipType shipType) {
        return NoaDTO.builder()
                .entries(new ArrayList<>(List.of(createEntryDTO(eta, etd, remarks, cargoOperations, cargoOperationsNotes, state))))
                .ship(createShipDTO(imo, vesselName, nationalityCode, callSign, ownerName, shipType.getValue()))
                .build();
    }

    private static EntryDTO createEntryDTO(ZonedDateTime eta, ZonedDateTime etd, String remarks, CargoOperations cargoOperations, String cargoOperationsNotes, NoaState state) {
        return EntryDTO.builder()
                .lastPort("last port")
                .nextPort("next port")
                .purpose("purpose")
                .remarks(remarks)
                .cargoOperations(cargoOperations.getValue())
                .cargoOperationsNotes(cargoOperationsNotes)
                .eta(eta)
                .etd(etd)
                .maxDraftArrival(BigDecimal.ONE)
                .maxDraftDeparture(BigDecimal.TWO)
                .completed(false)
                .state(state)
                .build();
    }

    private static ShipDTO createShipDTO(String imo, String vesselName, String nationalityCode, String callSign, String ownerName, String shipType) {
        return ShipDTO.builder()
                .imo(imo)
                .name(vesselName)
                .nationalityCode(nationalityCode)
                .callSign(callSign)
                .owner(ownerName)
                .grossTonnage(new BigDecimal("1.00"))
                .netTonnage(new BigDecimal("1.00"))
                .deadweight(new BigDecimal("1.00"))
                .length(new BigDecimal("1.00"))
                .shipType(shipType)
                .build();
    }

    private Ship constructShip() {
        var ship = new Ship();
        ship.setImo("1234567");
        ship.setName("name");
        ship.setNationalityCode("PL");
        ship.setCallSign("sign");
        ship.setOwner("owner");
        ship.setGrossTonnage(new BigDecimal("1.00"));
        ship.setNetTonnage(new BigDecimal("1.00"));
        ship.setDeadweight(new BigDecimal("1.00"));
        ship.setLength(new BigDecimal("1.00"));
        ship.setShipType(shipTypeRepository.findFirstBy());
        return ship;
    }

    public NoaDTO constructNoaDTO() {
        ZonedDateTime now = ZonedDateTime.now().withNano(0);

        return createNoaDTO("1234567", "name", "PL", "sign", "owner", now.plusDays(1), now.plusDays(2),
                cargoOperationsRepository.findFirstBy(), "start", "remarks", NoaState.SUBMITTED, shipTypeRepository.findFirstBy());
    }

    public Noa constructNoa() {
        LocalDateTime now = LocalDateTime.now().withNano(0);

        var noa = new Noa();
        noa.setShip(getShip());
        noa.setSentAt(now);
        noa.setUpdatedAt(now);
        noa.addAndSetCurrentEntry(constructEntry(now));
        return noa;
    }

    private Entry constructEntry(LocalDateTime dateTime) {
        Entry entry = new Entry();

        entry.setLastPort("lastPort");
        entry.setBerthNumber("2025/01");
        entry.setNextPort("nextPort");
        entry.setPurpose("purpose");
        entry.setRemarks("remarks");
        entry.setCargoOperations(cargoOperationsRepository.findFirstBy());
        entry.setCargoOperationsNotes("Cargo operations notes");
        entry.setEta(dateTime.plusDays(1));
        entry.setEtd(dateTime.plusDays(2));
        entry.setMaxDraftArrival(BigDecimal.ONE);
        entry.setMaxDraftDeparture(BigDecimal.TWO);
        entry.setCompleted(false);
        entry.setState(NoaState.SUBMITTED);
        entry.setIssuer(getFirstSavedUserData());

        return entry;
    }

    private Ship getShip() {
        return shipRepository.findFirstBy()
                .orElseGet(() -> shipRepository.save(constructShip()));
    }

    public UserData getFirstSavedUserData() {
        UserData userData = userDataRepository.findFirstBy();

        if (userData == null) {
            Company company = companyRepository.findFirstBy();
            if (company == null) {
                company = createAndSaveCompany("Company");
            }

            userData = userDataRepository.save(createUserData(company, UUID.fromString(authContext.getSubject())));
        }

        return userData;
    }

    public KeycloakUserDTO getKeycloakUserDto() {
        return KeycloakUserDTO.builder()
                .id("id")
                .email("email")
                .firstName("firstName")
                .lastName("lastName")
                .username("username")
                .enabled(true)
                .clientRoles(new MultivaluedHashMap<>())
                .attributes(new MultivaluedHashMap<>())
                .build();
    }

    private UserData createUserData(Company company, UUID uuid) {
        UserData user = new UserData();
        user.setCompany(company);
        user.setUserId(uuid);
        return user;
    }

    public Company createAndSaveCompany(String name) {
        Company company = new Company(name);
        return companyRepository.save(company);
    }

    public Provision createProvision(String unitName, BigDecimal price, Entry entry) {
        Unit unit = new Unit(unitName, 3, BigDecimal.ZERO);
        unitRepository.save(unit);
        CostType costType = new CostType();
        costType.setPrice(BigDecimal.valueOf(10));
        costType.setUnits(List.of(unit));
        costTypeRepository.save(costType);
        Provision provision = new Provision();
        provision.setCostType(costType);
        provision.setPrice(price);
        provision.setEntry(entry);
        provisionRepository.save(provision);
        return provision;
    }
}
