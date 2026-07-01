package pl.inero.seatech.quay.boundary.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class QuayOrBollardNotAvailableException extends RuntimeException {
    public QuayOrBollardNotAvailableException() {
        super("quay.unavailable");
    }
}
