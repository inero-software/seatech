package pl.inero.seatech.noa.boundary.services.stateprocessors;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.noa.boundary.exceptions.NoaException;
import pl.inero.seatech.noa.control.repositories.EntryRepository;
import pl.inero.seatech.noa.control.repositories.NoaRepository;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.NoaState;
import pl.inero.seatech.noa.entity.Entry;

import pl.inero.seatech.notifications.boundary.services.NotificationService;

import java.util.UUID;

import static pl.inero.seatech.noa.boundary.services.NoaService.getEntryByBid;

@RequiredArgsConstructor
public abstract class NoaStateProcessor {
    protected final NoaRepository noaRepository;
    protected final EntryRepository entryRepository;
    protected final NotificationService notificationService;
    protected final AuthContext authContext;

    protected abstract void validate(Entry entry, NoaState state) throws NoaException;

    public void process(UUID bid, UUID entryBid, NoaState state) {
        Noa noa = noaRepository.findByBid(bid).orElseThrow(() -> new NoaException(HttpStatus.NOT_FOUND, "Noa not found"));
        Entry entry = getEntryByBid(entryBid, noa, true, Noa::getEntries, Entry::getBid);
        validate(entry, state);

        boolean shouldSendNotification = shouldSendNotification(noa, entry);
        modifyState(noa, entryBid, state);

        if (shouldSendNotification) {
            sendNotification(noa, entry);
        }
    }

    protected void modifyState(Noa noa, UUID entryBid, NoaState state) {
        Entry entry = getEntryByBid(entryBid, noa, true, Noa::getEntries, Entry::getBid);
        entry.setState(state);
        entryRepository.save(entry);
    }

    protected abstract boolean shouldSendNotification(Noa noa, Entry entry);

    protected abstract void sendNotification(Noa noa, Entry entry);

}
