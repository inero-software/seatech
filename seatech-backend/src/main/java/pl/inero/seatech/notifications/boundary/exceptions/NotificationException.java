package pl.inero.seatech.notifications.boundary.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class NotificationException extends ResponseStatusException {
    public NotificationException(HttpStatus status, String message) {
        super(status, message);
    }
}
