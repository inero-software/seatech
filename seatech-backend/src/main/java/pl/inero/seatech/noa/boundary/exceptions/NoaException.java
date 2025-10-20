package pl.inero.seatech.noa.boundary.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class NoaException extends ResponseStatusException {
    public NoaException(HttpStatus status, String message) {
        super(status, message);
    }
}
