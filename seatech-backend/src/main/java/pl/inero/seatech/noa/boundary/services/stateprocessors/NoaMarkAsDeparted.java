package pl.inero.seatech.noa.boundary.services.stateprocessors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.auth.entity.Roles;
import pl.inero.seatech.noa.boundary.exceptions.NoaException;
import pl.inero.seatech.noa.control.repositories.EntryRepository;
import pl.inero.seatech.noa.control.repositories.NoaRepository;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.NoaState;
import pl.inero.seatech.notifications.boundary.services.NotificationService;

@Service
public class NoaMarkAsDeparted extends NoaStateProcessor {
    public NoaMarkAsDeparted(NoaRepository noaRepository, EntryRepository entryRepository, NotificationService notificationService, AuthContext authContext) {
        super(noaRepository, entryRepository, notificationService, authContext);
    }

    @Override
    protected void validate(Entry entry, NoaState state) throws NoaException {
        if (entry == null) {
            throw new NoaException(HttpStatus.NOT_FOUND, "Noa not found");
        }
        if (entry.getState() != NoaState.CONFIRMED && entry.getState() != NoaState.VERIFIED) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Only a confirmed or verified NoA can be marked as departed.");
        }
        if (!authContext.isUserInAnyRole(Roles.ROLE_PORT_COORDINATOR, Roles.ROLE_PORT_CONTROLLER)) {
            throw new NoaException(HttpStatus.FORBIDDEN, "Only port staff can mark NoAs as departed.");
        }

        if (entry.getAisArrival() == null || entry.getAisDeparture() == null) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "AIS arrival and departure times must be set.");
        }
    }

    @Override
    protected boolean shouldSendNotification(Noa noa, Entry entry) {
        return false;
    }

    @Override
    protected void sendNotification(Noa noa, Entry entry) {
    }
}
