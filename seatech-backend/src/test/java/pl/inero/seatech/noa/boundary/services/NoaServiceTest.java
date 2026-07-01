package pl.inero.seatech.noa.boundary.services;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.TestsConfig;
import pl.inero.seatech.auth.control.repositories.UserDataRepository;
import pl.inero.seatech.auth.entity.Roles;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.noa.boundary.controllers.dto.*;
import pl.inero.seatech.costtype.entity.CostTypeTag;
import pl.inero.seatech.noa.boundary.exceptions.NoaException;
import pl.inero.seatech.noa.boundary.mappers.NoaMapper;
import pl.inero.seatech.noa.control.repositories.CargoOperationsRepository;
import pl.inero.seatech.noa.control.repositories.EntryRepository;
import pl.inero.seatech.noa.control.repositories.NoaRepository;
import pl.inero.seatech.noa.entity.*;
import pl.inero.seatech.notifications.control.repositories.NotificationRepository;
import pl.inero.seatech.util.TestDataInitializer;
import pl.inero.seatech.vesselfinderapi.boundary.dto.EventType;
import pl.inero.seatech.vesselfinderapi.boundary.dto.PortCallDTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.when;

@SpringBootTest
@Import(TestsConfig.class)
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
public class NoaServiceTest {
    @Autowired
    private NoaService noaService;

    @Autowired
    private NoaMapper noaMapper;

    @Autowired
    private UserDataRepository userDataRepository;

    @Autowired
    private CostTypeRepository costTypeRepository;

    @Autowired
    private NoaRepository noaRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private TestDataInitializer testDataInitializer;

    @Autowired
    private PlatformTransactionManager platformTransactionManager;

    @Autowired
    private AppProperties appProperties;

    @Autowired
    private AuthContext authContext;

    @Autowired
    private EntryRepository entryRepository;
    
    @Autowired
    private CargoOperationsRepository cargoOperationsRepository;

    @Test
    public void givenNoa_whenSaveNoa_thenNoaIsSaved() {
        // given
        Noa noa = testDataInitializer.constructNoa();
        Ship ship = noa.getShip();

        // when
        noaService.saveNoa(noa);
        Noa savedNoa = noaService.getNoaByBid(noa.getBid());

        Ship savedShip = savedNoa.getShip();
        Entry savedEntry = savedNoa.getCurrentEntry();

        // then
        assertThat(savedNoa).isNotNull();
        assertThat(savedNoa.getId()).isEqualTo(noa.getId());
        assertThat(savedNoa.getBid()).isEqualTo(noa.getBid());
        assertThat(savedEntry.getIssuer()).isEqualTo(noa.getCurrentEntry().getIssuer());
        assertThat(savedEntry.getIssuerCompany()).isEqualTo(noa.getCurrentEntry().getIssuerCompany());
        assertThat(savedNoa.getSentAt()).isEqualTo(noa.getSentAt());
        assertThat(savedNoa.getUpdatedAt()).isEqualTo(noa.getUpdatedAt());
        assertThat(savedNoa.getEta()).isEqualTo(noa.getEta());
        assertVessel(savedShip, ship);
        assertEntry(savedEntry, noa.getCurrentEntry());
    }

    private static void assertEntry(Entry savedEntry, Entry entry) {
        assertThat(savedEntry).isNotNull();
        assertThat(savedEntry.getId()).isEqualTo(entry.getId());
        assertThat(savedEntry.getLastPort()).isEqualTo(entry.getLastPort());
        assertThat(savedEntry.getNextPort()).isEqualTo(entry.getNextPort());
        assertThat(savedEntry.getPurpose()).isEqualTo(entry.getPurpose());
        assertThat(savedEntry.getRemarks()).isEqualTo(entry.getRemarks());
        assertThat(savedEntry.getCargoOperations()).isEqualTo(entry.getCargoOperations());
        assertThat(savedEntry.getCargoOperationsNotes()).isEqualTo(entry.getCargoOperationsNotes());
        assertThat(savedEntry.getEta()).isEqualTo(entry.getEta());
        assertThat(savedEntry.getEtd()).isEqualTo(entry.getEtd());
        assertThat(savedEntry.getCompleted()).isEqualTo(entry.getCompleted());
        assertThat(savedEntry.getMaxDraftArrival().compareTo(entry.getMaxDraftArrival())).isEqualTo(0);
        assertThat(savedEntry.getMaxDraftDeparture().compareTo(entry.getMaxDraftDeparture())).isEqualTo(0);
        assertThat(savedEntry.getState()).isEqualTo(entry.getState());
    }

    private static void assertVessel(Ship savedShip, Ship ship) {
        assertThat(savedShip).isNotNull();
        assertThat(savedShip.getId()).isEqualTo(ship.getId());
        assertThat(savedShip.getImo()).isEqualTo(ship.getImo());
        assertThat(savedShip.getName()).isEqualTo(ship.getName());
        assertThat(savedShip.getNationalityCode()).isEqualTo(ship.getNationalityCode());
        assertThat(savedShip.getCallSign()).isEqualTo(ship.getCallSign());
        assertThat(savedShip.getOwner()).isEqualTo(ship.getOwner());
        assertThat(savedShip.getShipType()).isEqualTo(ship.getShipType());
        assertThat(savedShip.getGrossTonnage()).isEqualTo(ship.getGrossTonnage());
        assertThat(savedShip.getNetTonnage()).isEqualTo(ship.getNetTonnage());
        assertThat(savedShip.getDeadweight()).isEqualTo(ship.getDeadweight());
        assertThat(savedShip.getLength()).isEqualTo(ship.getLength());
    }

    @Test
    @Transactional
    public void givenNoaDTO_whenSaveNoa_thenNoaIsSaved() {
        // given
        NoaDTO noaDTO = testDataInitializer.constructNoaDTO();

        // when
        UUID assignedUUID = noaService.createNoa(noaDTO);
        Noa savedNoa = noaService.getNoaByBid(assignedUUID);
        Ship savedShip = savedNoa.getShip();
        Entry savedEntry = savedNoa.getCurrentEntry();

        // then
        assertThat(savedNoa).isNotNull();
        assertThat(noaDTO.getFirstEntry().getState()).isEqualTo(savedNoa.getCurrentEntry().getState());
        assertThat(DateUtils.zonedToLocal(noaDTO.getFirstEntry().getEta(), appProperties.getPortTimezoneId())).isEqualTo(savedNoa.getEta());
        assertThat(DateUtils.zonedToLocal(noaDTO.getFirstEntry().getEtd(), appProperties.getPortTimezoneId())).isEqualTo(savedNoa.getEtd());
        assertThat(noaDTO.getFirstEntry().getMaxDraftArrival()).isEqualTo(savedEntry.getMaxDraftArrival());
        assertThat(noaDTO.getFirstEntry().getMaxDraftDeparture()).isEqualTo(savedEntry.getMaxDraftDeparture());

        assertThat(noaDTO.getShip().getImo()).isEqualTo(savedShip.getImo());
        assertThat(noaDTO.getShip().getName()).isEqualTo(savedShip.getName());
        assertThat(noaDTO.getShip().getNationalityCode()).isEqualTo(savedShip.getNationalityCode());
        assertThat(noaDTO.getShip().getCallSign()).isEqualTo(savedShip.getCallSign());
        assertThat(noaDTO.getShip().getOwner()).isEqualTo(savedShip.getOwner());
        assertThat(noaDTO.getShip().getGrossTonnage()).isEqualTo(savedShip.getGrossTonnage());
        assertThat(noaDTO.getShip().getNetTonnage()).isEqualTo(savedShip.getNetTonnage());
        assertThat(noaDTO.getShip().getDeadweight()).isEqualTo(savedShip.getDeadweight());

        assertThat(noaDTO.getFirstEntry().getNextPort()).isEqualTo(savedEntry.getNextPort());
        assertThat(noaDTO.getFirstEntry().getPurpose()).isEqualTo(savedEntry.getPurpose());
        assertThat(noaDTO.getFirstEntry().getLastPort()).isEqualTo(savedEntry.getLastPort());
        assertThat(noaDTO.getFirstEntry().getCargoOperations()).isEqualTo(savedEntry.getCargoOperations().getValue());
        assertThat(noaDTO.getFirstEntry().getCargoOperationsNotes()).isEqualTo(savedEntry.getCargoOperationsNotes());
        assertThat(noaDTO.getFirstEntry().getRemarks()).isEqualTo(savedEntry.getRemarks());
    }

    @Test
    @Transactional
    public void givenNoaCreationDTO_whenSaveNoa_thenNoaAndProvisionsAreSaved() {
        // given
        CostType noUnitsCostType = costTypeRepository.findByTag(CostTypeTag.NO_UNITS_EXAMPLE);   // Crane start-up fee - DKK
        CostType oneUnitCostType = costTypeRepository.findByTag(CostTypeTag.ONE_UNIT_EXAMPLE);   // Cargo - DKK/ton
        CostType twoUnitsCostType = costTypeRepository.findByTag(CostTypeTag.TWO_UNITS_EXAMPLE); // Area lease - DKK/sqm/week

        NoaDTO noaDTO = testDataInitializer.constructNoaDTO();
        noaDTO.getEntries().getFirst().setProvisions(new ArrayList<>(List.of(
                new ProvisionDTO(
                        oneUnitCostType.getBid(),
                        new ArrayList<>(List.of(new ProvisionQuantity("ton", new BigDecimal("1.00")))),
                        "recipient1",
                        CommodityDirection.LOADING
                ),
                new ProvisionDTO(
                        noUnitsCostType.getBid(),
                        new ArrayList<>(List.of(new ProvisionQuantity(null, new BigDecimal("1.00")))),
                        "recipient2",
                        CommodityDirection.LOADING
                ),
                new ProvisionDTO(
                        twoUnitsCostType.getBid(),
                        new ArrayList<>(List.of(
                                new ProvisionQuantity("sqm", new BigDecimal("100.00")),
                                new ProvisionQuantity("week", new BigDecimal("3.00"))
                        )),
                        "recipient3",
                        CommodityDirection.DISCHARGING
                )
        )));

        // when
        UUID assignedUUID = noaService.createNoa(noaDTO);
        Noa savedNoa = noaService.getNoaByBid(assignedUUID);
        List<Provision> savedProvisions = savedNoa.collectProvisions();

        Provision savedNoUnitsProvision = savedProvisions.stream()
                .filter(provision -> provision.getCostType().equals(noUnitsCostType))
                .findFirst()
                .orElse(null);
        Provision savedOneUnitProvision = savedProvisions.stream()
                .filter(provision -> provision.getCostType().equals(oneUnitCostType))
                .findFirst()
                .orElse(null);
        Provision savedTwoUnitsProvision = savedProvisions.stream()
                .filter(provision -> provision.getCostType().equals(twoUnitsCostType))
                .findFirst()
                .orElse(null);

        // then
        assertThat(savedOneUnitProvision).isNotNull();
        assertThat(savedOneUnitProvision.getCostType()).isEqualTo(oneUnitCostType);
        assertThat(savedOneUnitProvision.getQuantities()).hasSize(1);
        assertThat(savedOneUnitProvision.getQuantities().getFirst().getUnit().getName()).isEqualTo("ton");
        assertThat(savedOneUnitProvision.getQuantities().getFirst().getValue()).isEqualTo(new BigDecimal("1.00"));
        assertThat(savedOneUnitProvision.getRecipient()).isEqualTo("recipient1");
        assertThat(savedOneUnitProvision.getCommodityDirection()).isEqualTo(CommodityDirection.LOADING);

        assertThat(savedNoUnitsProvision).isNotNull();
        assertThat(savedNoUnitsProvision.getCostType()).isEqualTo(noUnitsCostType);
        assertThat(savedNoUnitsProvision.getQuantities()).hasSize(1);
        assertThat(savedNoUnitsProvision.getQuantities().getFirst().getUnit()).isNull();
        assertThat(savedNoUnitsProvision.getQuantities().getFirst().getValue()).isEqualTo(new BigDecimal("1.00"));
        assertThat(savedNoUnitsProvision.getRecipient()).isEqualTo("recipient2");
        assertThat(savedNoUnitsProvision.getCommodityDirection()).isEqualTo(CommodityDirection.LOADING);

        assertThat(savedTwoUnitsProvision).isNotNull();
        assertThat(savedTwoUnitsProvision.getCostType()).isEqualTo(twoUnitsCostType);
        assertThat(savedTwoUnitsProvision.getQuantities()).hasSize(2);
        assertThat(savedTwoUnitsProvision.getQuantities()).anyMatch(q -> q.getUnit().getName().equals("sqm") && q.getValue().equals(new BigDecimal("100.00")));
        assertThat(savedTwoUnitsProvision.getQuantities()).anyMatch(q -> q.getUnit().getName().equals("week") && q.getValue().equals(new BigDecimal("3.00")));
        assertThat(savedTwoUnitsProvision.getRecipient()).isEqualTo("recipient3");
        assertThat(savedTwoUnitsProvision.getCommodityDirection()).isEqualTo(CommodityDirection.DISCHARGING);
    }

    @Test
    public void givenNoa_whenChangeState_thenStateIsChanged() {
        // given
        Noa noa = testDataInitializer.constructNoa();
        noaService.saveNoa(noa);
        String newState = NoaState.CANCELLED.toString();

        // when
        noaService.changeState(noa.getBid(), noa.getCurrentEntry().getBid(), newState);
        Noa savedNoa = noaService.getNoaByBid(noa.getBid());

        // then
        assertThat(savedNoa).isNotNull();
        assertThat(savedNoa.getCurrentEntry().getState().toString()).isEqualTo(newState);
    }

    @Test
    public void givenNewState_whenChangeStateOfInvalidNoa_thenExceptionIsThrown() {
        // given
        String newState = NoaState.CANCELLED.toString();

        // when
        Throwable thrown = catchThrowable(() -> noaService.changeState(UUID.randomUUID(), UUID.randomUUID(), newState));

        // then
        assertThat(thrown).isInstanceOf(NoaException.class);
    }

    @Test
    public void givenInvalidState_whenChangeStateOfNoa_thenExceptionIsThrown() {
        // given
        Noa noa = testDataInitializer.constructNoa();
        noaService.saveNoa(noa);
        String newState = "INVALID_STATE";

        // when
        Throwable thrown = catchThrowable(() -> noaService.changeState(noa.getBid(), noa.getCurrentEntry().getBid(), newState));

        // then
        assertThat(thrown).isInstanceOf(NoaException.class);
    }

    @Test
    @Transactional
    public void givenNoa_whenModify_thenNoaIsModified() {
        ZonedDateTime now = ZonedDateTime.now().withNano(0);

        // given
        Noa noa = testDataInitializer.constructNoa();
        noaService.saveNoa(noa);

        NoaDTO noaEdit = noaMapper.mapToDTO(noa);
        noaEdit.getShip().setImo("9876543");
        noaEdit.getShip().setName("newName");
        noaEdit.getShip().setNationalityCode("DE");
        noaEdit.getShip().setCallSign("newSign");
        noaEdit.getShip().setOwner("newOwner");
        noaEdit.getShip().setGrossTonnage(new BigDecimal("2.00"));
        noaEdit.getShip().setNetTonnage(new BigDecimal("2.00"));
        noaEdit.getShip().setDeadweight(new BigDecimal("2.00"));
        noaEdit.getFirstEntry().setNextPort("newNextPort");
        noaEdit.getFirstEntry().setPurpose("newPurpose");
        noaEdit.getFirstEntry().setLastPort("newLastPort");
        noaEdit.getFirstEntry().setCargoOperations(cargoOperationsRepository.findFirstBy().getValue());
        noaEdit.getFirstEntry().setCargoOperationsNotes("newCargoOperationsNotes");
        noaEdit.getFirstEntry().setRemarks("newRemarks");
        noaEdit.getFirstEntry().setEta(now.plusDays(2));
        noaEdit.getFirstEntry().setEtd(now.plusDays(3));
        noaEdit.getFirstEntry().setMaxDraftArrival(new BigDecimal("2.00"));
        noaEdit.getFirstEntry().setMaxDraftDeparture(new BigDecimal("3.00"));

        // when
        noaService.updateNoa(noaEdit, noaEdit.getFirstEntry().getBid(), List.of());
        Noa savedNoa = noaService.getNoaByBid(noa.getBid());
        Ship savedShip = savedNoa.getShip();
        Entry savedEntry = savedNoa.getEntries().getFirst();

        // then
        assertThat(savedNoa).isNotNull();

        assertThat(noaEdit.getShip().getImo()).isEqualTo(savedShip.getImo());
        assertThat(noaEdit.getShip().getName()).isEqualTo(savedShip.getName());
        assertThat(noaEdit.getShip().getNationalityCode()).isEqualTo(savedShip.getNationalityCode());
        assertThat(noaEdit.getShip().getCallSign()).isEqualTo(savedShip.getCallSign());
        assertThat(noaEdit.getShip().getOwner()).isEqualTo(savedShip.getOwner());
        assertThat(noaEdit.getShip().getGrossTonnage()).isEqualTo(savedShip.getGrossTonnage());
        assertThat(noaEdit.getShip().getNetTonnage()).isEqualTo(savedShip.getNetTonnage());
        assertThat(noaEdit.getShip().getDeadweight()).isEqualTo(savedShip.getDeadweight());

        assertThat(noaEdit.getFirstEntry().getNextPort()).isEqualTo(savedEntry.getNextPort());
        assertThat(noaEdit.getFirstEntry().getPurpose()).isEqualTo(savedEntry.getPurpose());
        assertThat(noaEdit.getFirstEntry().getLastPort()).isEqualTo(savedEntry.getLastPort());
        assertThat(noaEdit.getFirstEntry().getCargoOperations()).isEqualTo(savedEntry.getCargoOperations().getValue());
        assertThat(noaEdit.getFirstEntry().getCargoOperationsNotes()).isEqualTo(savedEntry.getCargoOperationsNotes());
        assertThat(noaEdit.getFirstEntry().getRemarks()).isEqualTo(savedEntry.getRemarks());
        assertThat(noaEdit.getFirstEntry().getMaxDraftArrival()).isEqualTo(savedEntry.getMaxDraftArrival());
        assertThat(noaEdit.getFirstEntry().getMaxDraftDeparture()).isEqualTo(savedEntry.getMaxDraftDeparture());
        assertThat(DateUtils.zonedToLocal(noaEdit.getFirstEntry().getEta(), appProperties.getPortTimezoneId())).isEqualTo(savedNoa.getEta());
        assertThat(DateUtils.zonedToLocal(noaEdit.getFirstEntry().getEtd(), appProperties.getPortTimezoneId())).isEqualTo(savedNoa.getEtd());
    }

    @Test
    public void givenInvalidNoa_whenModify_thenExceptionIsThrown() {
        // given
        UUID invalidUUID = UUID.randomUUID();
        NoaDTO noaEdit = testDataInitializer.constructNoaDTO();

        // when
        Throwable thrown = catchThrowable(() -> noaService.updateNoa(noaEdit, invalidUUID, List.of()));

        // then
        assertThat(thrown).isInstanceOf(NoaException.class);
    }

    @Test
    public void givenNoaBelongingToADifferentCompany_whenModify_thenExceptionIsThrown() {
        // given
        Noa noa = testDataInitializer.constructNoa();
        Company company = testDataInitializer.createAndSaveCompany("Another company");
        UserData otherUser = new UserData(UUID.randomUUID(), company);
        userDataRepository.save(otherUser);
        noa.getCurrentEntry().setIssuer(otherUser);
        noaService.saveNoa(noa);

        NoaDTO noaEdit = testDataInitializer.constructNoaDTO();
        noaEdit.getShip().setImo("9876543");

        // when
        Throwable thrown = catchThrowable(() -> noaService.updateNoa(noaEdit, noa.getCurrentEntry().getBid(), List.of()));

        // then
        assertThat(thrown).isInstanceOf(NoaException.class);
    }

    @Test
    public void givenNoaDTOWithIllegalState_whenSaveNoa_thenExceptionIsThrown() {
        // given
        NoaDTO noaDTO = testDataInitializer.constructNoaDTO();
        noaDTO.getFirstEntry().setState(NoaState.COMPLETED);

        // when
        Throwable thrown = catchThrowable(() -> noaService.createNoa(noaDTO));

        // then
        assertThat(thrown).isInstanceOf(NoaException.class);
    }

    @Test
    public void givenConfirmedNoa_whenArrived_thenNoaIsChanged() {
        // given
        LocalDateTime aisArrival = LocalDateTime.now().withNano(0);
        LocalDateTime declaredArrival = aisArrival.minusMinutes(15);
        LocalDateTime aisArrivalUTC = aisArrival.atZone(ZoneId.of(appProperties.getPortTimezoneId())).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();

        Noa noa = testDataInitializer.constructNoa();
        noa.getCurrentEntry().setState(NoaState.CONFIRMED);
        noa.setEta(declaredArrival);
        noa.setMultipleEntry(true);
        noaService.saveNoa(noa);
        Ship ship = noa.getShip();

        // when
        PortCallDTO portCallDTO = new PortCallDTO();
        portCallDTO.setImo(ship.getImo());
        portCallDTO.setEvent(EventType.ARRIVAL);
        portCallDTO.setTimestamp(DateUtils.formatDate(aisArrivalUTC, "yyyy-MM-dd HH:mm:ss 'UTC'"));

        noaService.handlePortCall(portCallDTO);

        // then
        Noa savedNoa = noaService.getNoaByBid(noa.getBid());
        assertThat(savedNoa.getCurrentEntry().getState()).isEqualTo(NoaState.CONFIRMED);
        assertThat(savedNoa.getAisArrival()).isEqualTo(aisArrival);
    }

    @Test
    public void givenConfirmedNoa_whenDeparted_thenNoaIsChanged() {
        // given
        TransactionStatus status = platformTransactionManager.getTransaction(new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRES_NEW));

        LocalDateTime aisDeparture = LocalDateTime.now().withNano(0);
        LocalDateTime declaredDeparture = aisDeparture.minusMinutes(15);
        LocalDateTime aisDepartureUTC = aisDeparture.atZone(ZoneId.of(appProperties.getPortTimezoneId())).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();

        Noa noa = testDataInitializer.constructNoa();
        noa.getCurrentEntry().setState(NoaState.CONFIRMED);

        noa.setEtd(declaredDeparture);
        noa.setEta(aisDeparture.minusDays(1));
        noa.setAisArrival(aisDeparture.minusDays(1));
        noaService.saveNoa(noa);
        platformTransactionManager.commit(status);

        Provision provision = testDataInitializer.createProvision("unit1", BigDecimal.TEN, noa.getCurrentEntry());
        provision.setEntry(noa.getCurrentEntry());
        noa.getCurrentEntry().setProvisions(List.of(provision));
        Ship ship = noa.getShip();

        // when
        PortCallDTO portCallDTO = new PortCallDTO();
        portCallDTO.setImo(ship.getImo());
        portCallDTO.setEvent(EventType.DEPARTURE);
        portCallDTO.setTimestamp(DateUtils.formatDate(aisDepartureUTC, "yyyy-MM-dd HH:mm:ss 'UTC'"));

        noaService.handlePortCall(portCallDTO);

        // then
        Noa savedNoa = noaService.getNoaByBid(noa.getBid());
        assertThat(savedNoa.getCurrentEntry().getState()).isEqualTo(NoaState.NOTICED_ABT_DEPARTURE);
        assertThat(savedNoa.getAisDeparture()).isEqualTo(aisDeparture);
    }

    @Test
    @Transactional
    public void givenNoa_whenUpdate_thenGetChangesReturnsCorrectChanges() {
        // given
        TransactionStatus status = platformTransactionManager.getTransaction(new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRES_NEW));

        Noa noa = testDataInitializer.constructNoa();
        noaService.saveNoa(noa);

        platformTransactionManager.commit(status);

        status = platformTransactionManager.getTransaction(new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRES_NEW));
        LocalDateTime updatedAt = noa.getUpdatedAt();
        LocalDateTime newUpdatedAt = updatedAt.plusDays(1);
        noa.setUpdatedAt(newUpdatedAt);
        noaService.saveNoa(noa);

        platformTransactionManager.commit(status);

        // when
        Noa savedNoa = noaService.getNoaByBid(noa.getBid());
        NoaDTO changes = noaService.getNoaRequestWithChanges(savedNoa.getBid()).getPreviousVersion();

        // then
        assertThat(changes).isNotNull();
        assertThat(changes.getUpdatedAt()).isEqualTo(updatedAt);
        assertThat(noa.getUpdatedAt()).isEqualTo(newUpdatedAt);
    }

    @Test
    void givenAutoDraftNoa_whenDelete_thenNotFound() {
        // given
        Noa noa = testDataInitializer.constructNoa();
        noa.getCurrentEntry().setState(NoaState.AUTO_DRAFT);
        noaService.saveNoa(noa);
        when(authContext.isUserInAnyRole(Roles.ROLE_PORT_COORDINATOR, Roles.ROLE_PORT_CONTROLLER)).thenReturn(true);

        // when
        noaService.removeNoa(noa.getBid());

        // then
        Throwable thrown = catchThrowable(() -> noaService.getNoaByBid(noa.getBid()));
        assertThat(thrown).isInstanceOf(NoaException.class);
    }

    @Test
    void givenConfirmedNoa_whenDelete_thenError() {
        // given
        Noa noa = testDataInitializer.constructNoa();
        noa.getCurrentEntry().setState(NoaState.CONFIRMED);
        noaService.saveNoa(noa);
        when(authContext.isUserInAnyRole(Roles.PORT_COORDINATOR)).thenReturn(true);

        // when
        Throwable thrown = catchThrowable(() -> noaService.removeNoa(noa.getBid()));

        // then
        assertThat(thrown).isInstanceOf(NoaException.class);
    }

    @AfterEach
    public void tearDown() {
        notificationRepository.deleteAll();
        noaRepository.deleteAll();
        entryRepository.deleteAll();
    }
}
