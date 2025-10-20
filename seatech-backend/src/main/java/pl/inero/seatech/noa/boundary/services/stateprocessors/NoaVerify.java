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
import pl.inero.seatech.noa.entity.NotificationMessage;
import pl.inero.seatech.notifications.boundary.services.NotificationService;
import pl.inero.seatech.notifications.utils.NoaNotificationMessageUtil;

@Service
public class NoaVerify extends NoaStateProcessor {
    public NoaVerify(NoaRepository noaRepository, EntryRepository entryRepository, NotificationService notificationService, AuthContext authContext) {
        super(noaRepository, entryRepository, notificationService, authContext);
    }

    @Override
    protected void validate(Entry entry, NoaState state) throws NoaException {
        if (entry == null) {
            throw new NoaException(HttpStatus.NOT_FOUND, "Entry not found");
        }

        if (entry.getState() != NoaState.NOTICED_ABT_DEPARTURE) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Cannot verify NoA in this state.");
        }

        if (!authContext.isUserInRole(Roles.ROLE_PORT_COORDINATOR)) {
            throw new NoaException(HttpStatus.FORBIDDEN, "Only port coordinator can verify NoAs.");
        }
    }

    @Override
    protected boolean shouldSendNotification(Noa noa, Entry entry) {
        return true;
    }

    @Override
    protected void sendNotification(Noa noa, Entry entry) {
        notificationService.sendNoaStatusUpdateToRole(
                NoaNotificationMessageUtil.prepareNotificationMessage(noa, NotificationMessage.NOTIFICATION_VERIFIED.getMessageKey()),
                Roles.PORT_CONTROLLER, noa, entry);
    }
}
