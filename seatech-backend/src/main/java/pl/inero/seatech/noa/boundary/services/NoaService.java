package pl.inero.seatech.noa.boundary.services;

import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.auth.boundary.services.UserDataService;
import pl.inero.seatech.auth.entity.Roles;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.company.boundary.services.CompanyService;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.imomanagement.blacklist.boundary.services.BlacklistService;
import pl.inero.seatech.imomanagement.ignorelist.boundary.services.IgnorelistService;
import pl.inero.seatech.imomanagement.multipleentrylist.boundary.services.MultipleEntryListService;
import pl.inero.seatech.noa.boundary.controllers.dto.*;
import pl.inero.seatech.noa.boundary.exceptions.NoaException;
import pl.inero.seatech.noa.boundary.mappers.BerthNumberGenerator;
import pl.inero.seatech.noa.boundary.mappers.EntryMapper;
import pl.inero.seatech.noa.boundary.mappers.NoaMapper;
import pl.inero.seatech.noa.boundary.services.stateprocessors.NoaStateProcessor;
import pl.inero.seatech.noa.boundary.services.stateprocessors.NoaStateProcessorFactory;
import pl.inero.seatech.noa.control.repositories.EntryRepository;
import pl.inero.seatech.noa.control.repositories.NoaRepository;
import pl.inero.seatech.noa.control.repositories.ProvisionRepository;
import pl.inero.seatech.noa.control.validators.Imo;
import pl.inero.seatech.noa.entity.*;
import pl.inero.seatech.notifications.boundary.services.NotificationService;
import pl.inero.seatech.notifications.utils.NoaNotificationMessageUtil;
import pl.inero.seatech.quay.boundary.exceptions.QuayOrBollardNotAvailableException;
import pl.inero.seatech.quay.boundary.services.QuayService;
import pl.inero.seatech.vesselfinderapi.boundary.dto.EventType;
import pl.inero.seatech.vesselfinderapi.boundary.dto.PortCallDTO;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static pl.inero.seatech.auth.entity.Attributes.COMPANY_ATTRIBUTE_KEY;

@Service
@Log
@RequiredArgsConstructor
public class NoaService {
    private final NoaMapper noaMapper;
    private final NoaRepository noaRepository;
    private final AuthContext authContext;
    private final UserDataService userDataService;
    private final CompanyService companyService;
    private final ProvisionRepository provisionRepository;
    private final ProvisionService provisionService;
    private final QuayService quayService;
    private final NoaFilterService noaFilterService;
    private final NotificationService notificationService;
    private final NoaRevisionService noaRevisionService;
    private final NoaStateProcessorFactory processorFactory;
    private final CostTypeRepository costTypeRepository;
    private final BlacklistService blacklistService;
    private final AppProperties appProperties;
    private final EntryService entryService;
    private final IgnorelistService ignorelistService;
    private final ShipService shipService;
    private final EntryRepository entryRepository;
    private final BerthNumberGenerator berthNumberGenerator;
    private final MultipleEntryListService multipleEntryListService;

    public static final List<NoaState> NON_EDITABLE_NOA_STATES = List.of(NoaState.NOTICED_ABT_DEPARTURE, NoaState.VERIFIED, NoaState.COMPLETED, NoaState.CANCELLED);
    public static final List<NoaState> VISIBLE_NOA_STATES = List.of(NoaState.SUBMITTED, NoaState.CONFIRMED, NoaState.NOTICED_ABT_DEPARTURE, NoaState.VERIFIED, NoaState.COMPLETED);
    private final EntryMapper entryMapper;

    private boolean isAnyCostTypeDisabled(Noa noa) {
        List<Provision> provisions = noa.collectProvisions();
        if (provisions == null || provisions.isEmpty()) return false;

        return provisions.stream()
                .map(Provision::getCostType)
                .anyMatch(CostType::isDisabled);
    }

    private boolean isAnyCostTypeDisabled(NoaDTO noa) {
        List<UUID> costTypeBids = noa.getEntries().stream()
                .map(EntryDTO::getProvisions)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .map(ProvisionDTO::getCostTypeBid)
                .toList();

        return costTypeRepository.countByBidInAndDisabled(costTypeBids, true) > 0;
    }

    private boolean entriesOverlap(NoaDTO noa) {
        List<EntryDTO> entries = new ArrayList<>(noa.getEntries());
        entries.sort(Comparator.comparing(EntryDTO::getEta));

        for (int i = 0; i < entries.size() - 1; i++) {
            EntryDTO current = entries.get(i);
            EntryDTO next = entries.get(i + 1);
            // ETD can be null if created by an AUTO_DRAFT
            if (current.getEtd() != null && next.getEta().isBefore(current.getEtd())) {
                return true;
            }
        }

        return false;
    }

    private boolean isAnyNewCostTypeDisabled(Noa oldNoa, NoaDTO newNoa) {
        List<Provision> oldProvisions = oldNoa.collectProvisions();

        Set<UUID> oldCostTypeBids = oldProvisions == null
                ? new HashSet<>()
                : oldProvisions.stream()
                .map(Provision::getCostType)
                .map(CostType::getBid)
                .collect(Collectors.toCollection(HashSet::new)); // Collectors.toSet() does not guarantee mutability

        Set<UUID> toCheck = newNoa.getEntries().stream()
                .map(EntryDTO::getProvisions)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .map(ProvisionDTO::getCostTypeBid)
                .collect(Collectors.toCollection(HashSet::new));

        toCheck.removeAll(oldCostTypeBids);
        return costTypeRepository.countByBidInAndDisabled(toCheck, true) > 0;
    }

    public Noa getNoaByBid(UUID uuid) {
        return noaRepository.findByBid(uuid).orElseThrow(() -> new NoaException(HttpStatus.NOT_FOUND, "Noa not found"));
    }

    public NoasWrapper getNoaList(NoaCriteriaDTO filter) {
        return noaMapper.mapToNoasWrapper(noaFilterService.list(filter), noaFilterService.getCount(filter));
    }

    public void saveNoa(Noa noa) {
        if (isAnyCostTypeDisabled(noa)) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "One or more cost types are disabled.");
        }

        noaRepository.save(noa);
    }

    @Transactional
    public UUID createNoa(NoaDTO request) {

        if (!request.isMultipleEntry()) {
            request.setEntries(List.of(request.getFirstEntry()));
        }

        if (isAnyCostTypeDisabled(request)) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "One or more cost types are disabled.");
        }

        if (request.getEntries().isEmpty()) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "No entries provided in the request.");
        }

        if (entriesOverlap(request)) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Entries overlap.");
        }

        String subject = authContext.getSubject();
        Noa noa;

        if (authContext.isUserInAnyRole(Roles.ROLE_SHIP_ADMIN, Roles.ROLE_PORT_CONTROLLER, Roles.ROLE_PORT_COORDINATOR)) {
            UserData issuer = userDataService.getOrCreate(UUID.fromString(subject), null);
            noa = noaMapper.mapToEntity(request, new NoaMapper.NoaMappingContext(issuer));
        } else {
            int companyId = authContext.<Long>getJwtClaim(COMPANY_ATTRIBUTE_KEY).intValue();
            Company company = companyService.getCompany(companyId);
            UserData issuer = userDataService.getOrCreate(UUID.fromString(subject), company);
            noa = noaMapper.mapToEntity(request, new NoaMapper.NoaMappingContext(issuer));
        }

        if (hasEntryMatch(noa, entry -> entry.getState() != NoaState.PRIVATE && entry.getState() != NoaState.SUBMITTED)) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Invalid state");
        }

        var ship = noa.getShip();

        if (hasEntryMatch(noa, entry -> entry.getState() == NoaState.AUTO_DRAFT) && ship != null && blacklistService.exists(ship.getImo())) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Vessel restricted");
        }

        var bid = noa.getBid();

        EntryDTO entry = request.getFirstEntry();
        if (SafeAccess.isNotNull(entry, EntryDTO::getQuayBid)) {
            setEntryBollardsAndQuay(noa.getCurrentEntry(), entry.getQuayBid(), entry.getBollardFrom(), entry.getBollardTo(), bid);
        }

        Noa savedNoa = noaRepository.save(noa);

        if (hasEntryMatch(noa, e -> e.getState() == NoaState.SUBMITTED)) {
            notificationService.sendNoaStatusUpdateToRole(NoaNotificationMessageUtil.prepareNotificationMessage(savedNoa, NotificationMessage.NOTIFICATION_SUBMITTED.getMessageKey()),
                    Roles.PORT_COORDINATOR, savedNoa, noa.getCurrentEntry());
        }

        return bid;
    }

    private boolean hasEntryMatch(Noa noa, Predicate<Entry> predicate) {
        return noa.getEntries().stream()
                .anyMatch(predicate);
    }

    public void changeState(UUID bid, UUID entryBid, String newState) {
        try {
            NoaState state = NoaState.valueOf(newState);
            NoaStateProcessor processor = processorFactory.getProcessor(state);
            processor.process(bid, entryBid, state);
        } catch (IllegalArgumentException e) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Invalid state");
        }
    }

    private boolean validateStateChange(Entry entry, EntryDTO entryDTO) {
        NoaState newState = entryDTO.getState();
        NoaState oldState = entry.getState();
        boolean isCoordinator = authContext.isUserInRole(Roles.ROLE_PORT_COORDINATOR);

        // Cannot change state from submitted to private
        if (oldState == NoaState.SUBMITTED && newState == NoaState.PRIVATE) {
            return false;
        }

        // Port Coordinator can edit a NoD and/or verify it
        if (isCoordinator && oldState == NoaState.NOTICED_ABT_DEPARTURE && (newState == NoaState.VERIFIED || newState == NoaState.NOTICED_ABT_DEPARTURE)) {
            return true;
        }

        // Cannot modify past noas
        return !NON_EDITABLE_NOA_STATES.contains(oldState);
    }

    public boolean isEntryUpdateForbidden(Entry entry) {
        // Cannot modify noa that was not created by the issuer (except for port staff)
        UUID userId = UUID.fromString(authContext.getSubject());
        UUID issuerId = SafeAccess.getOrNull(entry.getIssuer(), UserData::getUserId);
        UserData userData = userDataService.getOrCreateFromKeycloak(userId);

        UUID currentCompanyBid = SafeAccess.getOrNull(userData.getCompany(), Company::getBid);
        UUID noaCompanyBid = SafeAccess.getOrNull(entry.getIssuerCompany(), Company::getBid);
        boolean sameIssuer = Objects.equals(issuerId, userId);
        boolean sameCompany = (currentCompanyBid != null || noaCompanyBid != null) && Objects.equals(currentCompanyBid, noaCompanyBid);

        return authContext.isUserInAnyRole(Roles.ROLE_SHIP_ADMIN, Roles.ROLE_SHIPPING_AGENT) &&
                !sameIssuer &&
                !sameCompany;
    }

    public boolean isNoaRemovalForbidden(Noa noa) {
        return !authContext.isUserInAnyRole(Roles.ROLE_PORT_COORDINATOR, Roles.ROLE_PORT_CONTROLLER) || !areAllEntriesInGivenState(noa, NoaState.AUTO_DRAFT);
    }

    private boolean areAllEntriesInGivenState(Noa noa, NoaState state) {
        return noa.getEntries().stream()
                .allMatch(entry -> entry.getState() == state);
    }

    @Transactional
    public void updateNoa(NoaDTO noaRequest, UUID entryBid) {
        Noa noa = getNoaByBid(noaRequest.getBid());

        if (isAnyNewCostTypeDisabled(noa, noaRequest)) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "One or more cost types are disabled.");
        }

        validateStateChange(noaRequest, noa, entryBid);
        EntryDTO requestedEntry = getEntryByBid(entryBid, noaRequest, false, NoaDTO::getEntries, EntryDTO::getBid);

        Entry existingEntry = getEntryByBid(entryBid, noa, false, Noa::getEntries, Entry::getBid);

        if (existingEntry != null && isEntryUpdateForbidden(existingEntry)) {
            throw new NoaException(HttpStatus.FORBIDDEN, "Cannot edit this noa.");
        }

        if (entriesOverlap(noaRequest)) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Entries overlap.");
        }

        var imo = SafeAccess.getOrNull(noaRequest.getShip(), ShipDTO::getImo);

        if (blacklistService.exists(imo)) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Vessel restricted");
        }

        boolean isCoordinator = authContext.isUserInRole(Roles.ROLE_PORT_COORDINATOR);
        if (existingEntry != null && requestedEntry != null) {
            verifyAndUpdateBollardsAndQuay(requestedEntry, existingEntry);
        }
        updateNoa(noa, noaRequest, isCoordinator, entryBid);

        Noa savedNoa = noaRepository.save(noa);
        Entry entry = NoaService.getEntryByBid(entryBid, savedNoa, true, Noa::getEntries, Entry::getBid);
        sendNotification(savedNoa, entry.getState(), entry);
    }

    private void verifyAndUpdateBollardsAndQuay(EntryDTO requestedEntry, Entry existingEntry) {
        boolean hasQuayId = requestedEntry.getQuayBid() != null;
        boolean hasQuay = existingEntry.getQuay() != null;

        if (hasQuayId || hasQuay) {
            boolean isQuayChanged = !hasQuayId ||
                    (hasQuay && !Objects.equals(requestedEntry.getQuayBid(), existingEntry.getQuay().getBid()));

            boolean isBollardRangeChanged =
                    !Objects.equals(requestedEntry.getBollardFrom(), existingEntry.getBollardFrom()) ||
                            !Objects.equals(requestedEntry.getBollardTo(), existingEntry.getBollardTo());

            if (isQuayChanged || isBollardRangeChanged) {
                updateEntryBollardsAndQuay(
                        existingEntry,
                        requestedEntry.getQuayBid(),
                        requestedEntry.getBollardFrom(),
                        requestedEntry.getBollardTo()
                );
            }
        }
    }

    private void validateStateChange(NoaDTO noaRequest, Noa noa, UUID entryBid) {
        EntryDTO requestedEntry = getEntryByBid(entryBid, noaRequest, true, NoaDTO::getEntries, EntryDTO::getBid);
        Entry originalEntry = getEntryByBid(entryBid, noa, true, Noa::getEntries, Entry::getBid);
        if (requestedEntry != null) {
            if (!validateStateChange(originalEntry, requestedEntry)) {
                throw new NoaException(HttpStatus.BAD_REQUEST, "Invalid state change");
            }
        }
    }

    private void updateNoa(@NotNull Noa noa, @NotNull NoaDTO dto, boolean updateAISDates, UUID entryBid) {
        shipService.updateShip(noa.getShip(), dto.getShip());

        List<Entry> existingEntries = new ArrayList<>(noa.getEntries());
        EntryDTO requestedEntry = getEntryByBid(entryBid, dto, true, NoaDTO::getEntries, EntryDTO::getBid);
        boolean entryUpdated = false;

        for (Entry existingEntry : existingEntries) {
            if (entryBid.equals(existingEntry.getBid())) {
                if (requestedEntry != null) {
                    entryService.updateEntry(existingEntry, requestedEntry, updateAISDates);
                    sendNotification(noa, requestedEntry.getState(), existingEntry);
                    entryUpdated = true;
                }
                break;
            }
        }

        if (!entryUpdated && requestedEntry != null) {
            Entry newEntry = entryMapper.mapToEntity(requestedEntry, new EntryMapper.EntryMappingContext(appProperties.getPortTimezoneId(), userDataService.get(UUID.fromString(this.authContext.getSubject())), noa.getShip()));
            newEntry.setNoa(noa);
            newEntry.setBerthNumber(noa.getBerthNumber().trim() + "/" + (noa.getEntries().size() + 1));
            noa.addEntry(newEntry);
            sendNotification(noa, newEntry.getState(), newEntry);
            entryRepository.save(newEntry);
            provisionRepository.saveAll(newEntry.getProvisions());
        }
        // Disallow disabling multiple entry when there is more than one entry
        if (noa.getEntries().size() > 1) {
            noa.setMultipleEntry(true);
        } else {
            noa.setMultipleEntry(dto.isMultipleEntry());
        }
        noa.setUpdatedAt(LocalDateTime.now());
    }

    private void sendNotification(Noa noa, NoaState state, Entry entry) {
        UUID userId = SafeAccess.getOrNull(entry.getIssuer(), UserData::getUserId);
        UUID companyBid = SafeAccess.getOrNull(entry.getIssuerCompany(), Company::getBid);

        switch (state) {
            case CONFIRMED -> notificationService.sendNoaStatusUpdateToUser(
                    NoaNotificationMessageUtil.prepareNotificationMessage(noa, NotificationMessage.NOTIFICATION_CONFIRMATION.getMessageKey()),
                    String.valueOf(userId),
                    companyBid,
                    noa,
                    entry
            );
            case REJECTED -> notificationService.sendNoaStatusUpdateToUser(
                    NoaNotificationMessageUtil.prepareNotificationMessage(noa, entry.getRejectionComment()),
                    String.valueOf(userId),
                    companyBid,
                    noa,
                    entry
            );
            case SUBMITTED -> notificationService.sendNoaStatusUpdateToRole(
                    NoaNotificationMessageUtil.prepareNotificationMessage(noa, NotificationMessage.NOTIFICATION_EDIT.getMessageKey()),
                    Roles.PORT_COORDINATOR,
                    noa,
                    entry
            );
            case VERIFIED -> notificationService.sendNoaStatusUpdateToRole(
                    NoaNotificationMessageUtil.prepareNotificationMessage(noa, NotificationMessage.NOTIFICATION_VERIFIED.getMessageKey()),
                    Roles.PORT_CONTROLLER,
                    noa,
                    entry
            );
        }
    }

    public NoaWithChanges getNoaRequestWithChanges(UUID bid) {
        Noa noa = getNoaByBid(bid);
        if (noa == null) throw new NoaException(HttpStatus.NOT_FOUND, "Noa not found");

        NoaWithChanges noaRequestWithPreviousVersion = new NoaWithChanges();
        List<Entry> filtered = new ArrayList<>(noaFilterService.filterEntriesForNoa(noa, true));
        noa.getEntries().clear();
        noa.getEntries().addAll(filtered);
        NoaDTO noaRequest = noaMapper.mapToDTO(noa);
        noaRequestWithPreviousVersion.setNoa(noaRequest);
        try {
            Noa previousVersion = noaRevisionService.getPreviousVersion(noa);
            if (previousVersion != null) {
                noaRequestWithPreviousVersion.setPreviousVersion(noaMapper.mapToDTO(previousVersion));
            }
        } catch (Exception ignored) {
            // The migration V20 changed how data is stored across entities, so if the previous version is from before
            // the migration, it will contain null ship and entries. If this happens, don't include partial previous
            // version. It will stop being relevant once all NoAs created before the migration are updated at least once.
        }

        return noaRequestWithPreviousVersion;
    }

    /**
     * Returns a list of NoaDTO with all the NOAs present on a given quay in the specified date range.
     *
     * @param quayBid   the ID of the quay
     * @param startDate the start date of the date range
     * @param endDate   the end date of the date range
     * @return a list of NoaDTO containing the NOAs present on the quay in the specified date range
     */
    public List<NoaDTO> getBollardOccupancyWithDetails(UUID quayBid, LocalDateTime startDate, LocalDateTime endDate) {
        return noaMapper.mapToDTOList(noaRepository.findByQuayAndStatesAndDateRange(quayBid, VISIBLE_NOA_STATES, startDate, endDate));
    }

    public List<NoaDTO> getBollardOccupancy(UUID quayBid, LocalDateTime startDate, LocalDateTime endDate) {
        if (authContext.isUserInAnyRole(Roles.ROLE_PORT_COORDINATOR, Roles.ROLE_ADMIN, Roles.ROLE_PORT_CONTROLLER, Roles.ROLE_VIEWER)) {
            return getBollardOccupancyWithDetails(quayBid, startDate, endDate);
        }
        return noaMapper.mapToOccupancyDTOList(noaRepository.findByQuayAndStatesAndDateRange(quayBid, VISIBLE_NOA_STATES, startDate, endDate));
    }

    public void updateEntryBollardsAndQuay(Entry entry, UUID quayBid, Integer bollardFrom, Integer bollardTo) {
        if (isEntryUpdateForbidden(entry)) {
            throw new NoaException(HttpStatus.FORBIDDEN, "Cannot edit this noa.");
        }

        setEntryBollardsAndQuay(entry, quayBid, bollardFrom, bollardTo, entry.getNoa().getBid());
        entry.setState(NoaState.CONFIRMED);
        entryRepository.save(entry);
    }

    public void setEntryBollardsAndQuay(Entry entry, UUID quayBid, Integer bollardFrom, Integer bollardTo, UUID noaBid) {
        if (entry.getState() == NoaState.CANCELLED) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Cannot edit cancelled NoA.");
        }

        // Check if the quay and bollards are available
        List<NoaDTO> occupancy = getBollardOccupancyWithDetails(quayBid, entry.getEta(), entry.getEtd());
        boolean isAvailable = occupancy.stream().noneMatch(n ->
                !n.getBid().equals(noaBid) && n.getEntries().stream().anyMatch(e ->
                        e.getBollardFrom() != null && e.getBollardTo() != null &&
                                e.getBollardFrom() <= bollardTo && e.getBollardTo() >= bollardFrom &&
                                DateUtils.zonedToLocal(e.getEtd(), appProperties.getPortTimezoneId()).isAfter(entry.getEta()) &&
                                DateUtils.zonedToLocal(e.getEta(), appProperties.getPortTimezoneId()).isBefore(entry.getEtd())
                )
        );

        if (!isAvailable) {
            throw new QuayOrBollardNotAvailableException();
        }

        entry.setQuay(quayService.getQuayByBid(quayBid));
        entry.setBollardFrom(bollardFrom);
        entry.setBollardTo(bollardTo);
    }

    @Transactional
    public void rejectNoa(NoaDTO request, UUID entryBid) {
        if (!authContext.isUserInRole(Roles.ROLE_PORT_COORDINATOR)) {
            throw new NoaException(HttpStatus.FORBIDDEN, "Only port coordinator can reject NoAs.");
        }

        UUID bid = SafeAccess.getOrNull(request, NoaDTO::getBid);
        Noa noa = getNoaByBid(bid);

        if (noa == null) throw new NoaException(HttpStatus.NOT_FOUND, "Noa not found");

        Entry entry = getEntryByBid(entryBid, noa, true, Noa::getEntries, Entry::getBid);

        if (isAnyNewCostTypeDisabled(noa, request)) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "One or more cost types are disabled.");
        }
        if (isEntryUpdateForbidden(entry)) {
            throw new NoaException(HttpStatus.FORBIDDEN, "Cannot edit this noa.");
        }

        updateNoa(request, entryBid);
    }

    private Entry createNoaOrEntryFromPortCall(String imo, LocalDateTime eventTime) {
        if (blacklistService.exists(imo)) {
            log.warning("Vessel " + imo + " is on the blacklist. NoA will not be created.");
            return null;
        }
        if (ignorelistService.exists(imo)) {
            log.warning("Vessel " + imo + " is on the ignore list. NoA will not be created.");
            return null;
        }
        Optional<Noa> fittingNoa = noaRepository.findFirstMultipleEntryByImoAndEntryEtaMonth(imo, eventTime);

        Entry entry = new Entry();
        entry.setState(NoaState.AUTO_DRAFT);
        entry.setAisArrival(eventTime);
        entry.setEta(eventTime);
        if (fittingNoa.isPresent()) {
            log.info("Noa already exists for IMO " + imo + " at " + eventTime + ". Creating a new entry for this NoA.");
            copyDataFromLatestEntry(fittingNoa, entry);
            entryRepository.save(entry);
        }
        else {
            LocalDateTime now = LocalDateTime.now();
            Noa noa = new Noa();
            noa.setSentAt(now);
            noa.setUpdatedAt(now);
            noa.setShip(shipService.getOrCreate(imo));
            noa.setMultipleEntry(multipleEntryListService.exists(imo));
            noa.setBerthNumber(berthNumberGenerator.generate(eventTime));
            entry.setBerthNumber(noa.getBerthNumber().trim() + "/1");
            noa.addEntry(entry);
            noaRepository.save(noa);
            entry.setNoa(noa);
            entryRepository.save(entry);
        }
        return entry;
    }

    private void copyDataFromLatestEntry(Optional<Noa> fittingNoa, Entry entry) {
        Noa noa = fittingNoa.get();
        entry.setBerthNumber(noa.getBerthNumber().trim() + "/" + (noa.getEntries().size() + 1));

        Entry lastEntry = noa.getEntries().stream()
                .filter(e -> e.getBerthNumber() != null)
                .max(Comparator.comparing(Entry::getBerthNumber, Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);

        if (lastEntry != null) {
            BeanUtils.copyProperties(lastEntry, entry, "id", "bid", "berthNumber", "aisArrival", "aisDeparture", "eta", "etd", "state");
            entry.setProvisions(new ArrayList<>(lastEntry.getProvisions()));
        }

        UserData firstIssuer = noa.getEntries().stream()
                .sorted(Comparator.comparing(Entry::getBerthNumber, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(Entry::getIssuer)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);

        if (firstIssuer != null) {
            log.info("Assigning issuer " + firstIssuer.getUserId() + " to the new entry.");
            entry.setIssuer(firstIssuer);
            entry.setState(NoaState.SUBMITTED);

            notificationService.sendNoaStatusUpdateToUser(
                    NoaNotificationMessageUtil.prepareNotificationMessage(fittingNoa.get(), NotificationMessage.NOTIFICATION_NOA_ASSIGNED.getMessageKey()),
                    firstIssuer.getUserId().toString(), SafeAccess.getOrNull(firstIssuer.getCompany(), Company::getBid), fittingNoa.get(), entry);
        }
    }

    private void handleArrival(@Imo String imo, LocalDateTime eventTimeInPortZone) {
        List<Entry> matches = noaFilterService.findArrivalCandidates(imo);

        String timeInPortZoneString = DateUtils.formatDate(eventTimeInPortZone, "yyyy-MM-dd HH:mm:ss");

        if (matches.isEmpty()) {
            log.info(imo + " arrived at " + eventTimeInPortZone + " but no confirmed entry found. Creating a new one.");
            Entry entry = createNoaOrEntryFromPortCall(imo, eventTimeInPortZone);
            if (entry != null) {
                notificationService.sendNoaStatusUpdateToRole(
                        NoaNotificationMessageUtil.prepareNotificationMessage(entry.getNoa(), timeInPortZoneString, NotificationMessage.NOTIFICATION_NO_CONFIRMED_NOA.getMessageKey()),
                        Roles.PORT_COORDINATOR,
                        entry.getNoa(),
                        entry
                );
            }
            return;
        }

        if (matches.size() >= 2) {
            log.info(imo + " arrived at " + eventTimeInPortZone + " but more than one confirmed entry found");
            notificationService.sendNoaStatusUpdateToRole(
                    NoaNotificationMessageUtil.prepareNotificationMessage(null, timeInPortZoneString, NotificationMessage.NOTIFICATION_MANY_ARRIVALS.getMessageKey()),
                    Roles.PORT_COORDINATOR,
                    null,
                    null
            );
            return;
        }

        Entry entry = matches.getFirst();
        entry.setAisArrival(eventTimeInPortZone);
        entryRepository.save(entry);
        log.info(imo + " arrived at " + eventTimeInPortZone + ". Entry updated.");
    }

    private void handleDeparture(@Imo String imo, LocalDateTime eventTimeInPortZone) {
        List<Entry> matches = noaFilterService.findDepartureCandidates(imo, eventTimeInPortZone);

        String timeInPortZoneString = DateUtils.formatDate(eventTimeInPortZone, "yyyy-MM-dd HH:mm:ss");

        if (matches.isEmpty()) {
            log.info(imo + " departed at " + eventTimeInPortZone + " but no confirmed NoA found");
            notificationService.sendNoaStatusUpdateToRole(
                    NoaNotificationMessageUtil.prepareNotificationMessage(null, timeInPortZoneString, NotificationMessage.NOTIFICATION_NO_PLANNED.getMessageKey()),
                    Roles.PORT_COORDINATOR,
                    null,
                    null
            );
            return;
        }

        if (matches.size() >= 2) {
            log.info(imo + " departed at " + eventTimeInPortZone + " but more than one confirmed NoA found");
            notificationService.sendNoaStatusUpdateToRole(
                    NoaNotificationMessageUtil.prepareNotificationMessage(null, timeInPortZoneString, NotificationMessage.NOTIFICATION_MANY_DEPARTURES.getMessageKey()),
                    Roles.PORT_COORDINATOR,
                    null,
                    null
            );
            return;
        }

        Entry entry = matches.getFirst();
        entry.setAisDeparture(eventTimeInPortZone);
        if (entry.getEtd() == null) {
            entry.setEtd(eventTimeInPortZone);
        }

      if (entry.getIssuer() != null) {
            entry.setState(NoaState.NOTICED_ABT_DEPARTURE);
        }
        entryRepository.save(entry);
        log.info(imo + " departed at " + eventTimeInPortZone + ". NoA updated.");

        notificationService.sendNoaStatusUpdateToRole(NoaNotificationMessageUtil.prepareNotificationMessage(entry.getNoa(), NotificationMessage.NOTIFICATION_NOTICED_ABT_DEPARTURE.getMessageKey()), Roles.PORT_COORDINATOR, entry.getNoa(), entry);
    }

    public void handlePortCall(PortCallDTO portCall) {
        String imo = portCall.getImo();
        EventType event = portCall.getEvent();
        LocalDateTime eventTimeUTC = DateUtils.stringToLocalDateTime(portCall.getTimestamp(), "yyyy-MM-dd HH:mm:ss 'UTC'");
        LocalDateTime eventTimeInPortZone = eventTimeUTC.atZone(ZoneOffset.UTC).withZoneSameInstant(ZoneId.of(appProperties.getPortTimezoneId())).toLocalDateTime();

        if (event == EventType.ARRIVAL) {
            handleArrival(imo, eventTimeInPortZone);
        } else if (event == EventType.DEPARTURE) {
            handleDeparture(imo, eventTimeInPortZone);
        }
    }

    public void changeIssuer(UUID noaBid, UUID entryBid, String issuerId) {
        Noa noa = getNoaByBid(noaBid);
        if (noa == null) throw new NoaException(HttpStatus.NOT_FOUND, "Noa not found");

        Entry entry = getEntryByBid(entryBid, noa, true, Noa::getEntries, Entry::getBid);

        UUID userId;
        try {
            userId = UUID.fromString(issuerId);
        } catch (IllegalArgumentException e) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Invalid user ID");
        }

        UserData issuer = userDataService.getOrCreateFromKeycloak(userId);
        if (issuer == null) {
            throw new NoaException(HttpStatus.NOT_FOUND, "Issuer not found");
        }

        entry.setIssuer(issuer);
        entry.setState(NoaState.SUBMITTED);
        if (StringUtils.isBlank(noa.getBerthNumber())) {
            noa.setBerthNumber(berthNumberGenerator.generate(entry.getEta()));
            entry.setBerthNumber((noa.getBerthNumber().trim() + "/" + (noa.getEntries().size())));
        }
        notificationService.sendNoaStatusUpdateToUser(
                NoaNotificationMessageUtil.prepareNotificationMessage(noa, NotificationMessage.NOTIFICATION_NOA_ASSIGNED.getMessageKey()),
                issuerId, SafeAccess.getOrNull(issuer.getCompany(), Company::getBid), noa, entry);
        noaRepository.save(noa);
    }

    public void removeNoa(UUID noaBid) {
        Noa noa = getNoaByBid(noaBid);
        if (noa == null) throw new NoaException(HttpStatus.NOT_FOUND, "Noa not found");

        if (isNoaRemovalForbidden(noa)) {
            throw new NoaException(HttpStatus.FORBIDDEN, "Cannot remove this noa.");
        }
        noaRepository.delete(noa);
    }

    public void addEntryToNoa(UUID noaBid, NoaDTO noaDTO) {
        Noa noa = getNoaByBid(noaBid);
        if (noa == null) throw new NoaException(HttpStatus.NOT_FOUND, "Noa not found");

        EntryDTO entryDTO = noaDTO.getEntries().getLast();
        String subject = authContext.getSubject();
        UserData issuer;
        if (authContext.isUserInRole(Roles.ROLE_SHIP_ADMIN)) {
            issuer = userDataService.getOrCreate(UUID.fromString(subject), null);
        } else {
            Long companyId = authContext.<Long>getJwtClaim(COMPANY_ATTRIBUTE_KEY);
            Company company = companyId == null ? null : companyService.getCompany(companyId.intValue());
            issuer = userDataService.getOrCreate(UUID.fromString(subject), company);
        }
        Entry entry = entryMapper.mapToEntity(entryDTO, new EntryMapper.EntryMappingContext(appProperties.getPortTimezoneId(), issuer, noa.getShip()));
        entry.setNoa(noa);
        entry.setBerthNumber(noa.getBerthNumber().trim() + "/" + (noa.getEntries().size() + 1));
        noa.addEntry(entry);

        if (SafeAccess.isNotNull(entryDTO, EntryDTO::getQuayBid)) {
            setEntryBollardsAndQuay(entry, entryDTO.getQuayBid(), entryDTO.getBollardFrom(), entryDTO.getBollardTo(), noaBid);
        }
        entryRepository.save(entry);
        noaRepository.save(noa);
    }

    public static <T, E> E getEntryByBid(
            UUID entryBid,
            T noa,
            boolean throwIfNotFound,
            java.util.function.Function<T, List<E>> entriesExtractor,
            java.util.function.Function<E, UUID> bidExtractor
    ) {
        if (throwIfNotFound) {
            return entriesExtractor.apply(noa).stream()
                    .filter(e -> bidExtractor.apply(e).equals(entryBid))
                    .findFirst()
                    .orElseThrow(() -> new NoaException(HttpStatus.NOT_FOUND, "Entry with bid " + entryBid + " not found"));
        } else {
            return entriesExtractor.apply(noa).stream()
                    .filter(e -> bidExtractor.apply(e).equals(entryBid))
                    .findFirst()
                    .orElse(null);
        }
    }
}
