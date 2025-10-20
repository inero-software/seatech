package pl.inero.seatech.company.boundary.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class CompanyException extends ResponseStatusException {
    public CompanyException(HttpStatus status, String message) {
        super(status, message);
    }
}
