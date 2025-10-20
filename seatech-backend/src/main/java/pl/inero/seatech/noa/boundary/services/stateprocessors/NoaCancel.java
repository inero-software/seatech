package pl.inero.seatech.noa.boundary.services.stateprocessors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.auth.entity.Roles;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.noa.boundary.exceptions.NoaException;
import pl.inero.seatech.noa.boundary.services.NoaService;
import pl.inero.seatech.noa.control.repositories.EntryRepository;
import pl.inero.seatech.noa.control.repositories.NoaRepository;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.NoaState;
import pl.inero.seatech.noa.entity.NotificationMessage;
import pl.inero.seatech.notifications.boundary.services.NotificationService;
import pl.inero.seatech.notifications.utils.NoaNotificationMessageUtil;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class NoaCancel extends NoaStateProcessor {
    private static final List<NoaState> cancellableByIssuer = List.of(NoaState.PRIVATE, NoaState.SUBMITTED, NoaState.CONFIRMED, NoaState.REJECTED);
    private static final List<NoaState> cancellableByCoordinator = List.of(NoaState.AUTO_DRAFT, NoaState.SUBMITTED, NoaState.CONFIRMED, NoaState.REJECTED, NoaState.NOTICED_ABT_DEPARTURE);

    public NoaCancel(NoaRepository noaRepository, EntryRepository entryRepository, NotificationService notificationService, AuthContext authContext) {
        super(noaRepository, entryRepository, notificationService, authContext);
    }

    @Override
    protected void modifyState(Noa noa, UUID entryBid, NoaState state) {
        Entry entry = NoaService.getEntryByBid(entryBid, noa, true, Noa::getEntries, Entry::getBid);
        entry.setQuay(null);
        entry.setBollardFrom(null);
        entry.setBollardTo(null);
        super.modifyState(noa, entryBid, state);
    }

    @Override
    protected void validate(Entry entry, NoaState state) throws NoaException {
        if (authContext.isUserInAnyRole(Roles.ROLE_SHIP_ADMIN, Roles.ROLE_SHIPPING_AGENT)) {
            UUID userId = UUID.fromString(authContext.getSubject());
            UUID issuerId = SafeAccess.getOrNull(entry.getIssuer(), UserData::getUserId);
            if (!Objects.equals(issuerId, userId)) {
                throw new NoaException(HttpStatus.FORBIDDEN, "You can only cancel your own NoAs.");
            }

            if (entry.getAisArrival() != null || entry.getAisDeparture() != null) {
                throw new NoaException(HttpStatus.BAD_REQUEST, "Cannot cancel NoA regarding a vessel which arrived.");
            }

            if (!cancellableByIssuer.contains(entry.getState())) {
                throw new NoaException(HttpStatus.BAD_REQUEST, "Cannot cancel a NoA in this state.");
            }
        }
        else if (authContext.isUserInRole(Roles.ROLE_PORT_COORDINATOR)) {
            if (!cancellableByCoordinator.contains(entry.getState())) {
                throw new NoaException(HttpStatus.BAD_REQUEST, "Cannot cancel a NoA in this state.");
            }
        }
        else {
            throw new NoaException(HttpStatus.FORBIDDEN, "You are not allowed to cancel a NoA.");
        }
    }

    @Override
    protected boolean shouldSendNotification(Noa noa, Entry entry) {
        return entry.getState() != NoaState.PRIVATE;
    }

    @Override
    protected void sendNotification(Noa noa, Entry entry) {
        notificationService.sendNoaStatusUpdateToRole(
                NoaNotificationMessageUtil.prepareNotificationMessage(noa, NotificationMessage.NOTIFICATION_CANCELLED.getMessageKey()),
                Roles.PORT_COORDINATOR, noa, entry);
    }
}

