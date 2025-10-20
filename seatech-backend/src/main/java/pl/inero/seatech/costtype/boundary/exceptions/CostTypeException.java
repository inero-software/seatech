package pl.inero.seatech.costtype.boundary.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class CostTypeException extends ResponseStatusException {
    public CostTypeException(HttpStatus status, String message) {
        super(status, message);
    }
}
