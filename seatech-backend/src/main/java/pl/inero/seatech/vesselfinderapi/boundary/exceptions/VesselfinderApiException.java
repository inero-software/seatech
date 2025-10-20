package pl.inero.seatech.vesselfinderapi.boundary.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;

@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
public class VesselfinderApiException extends ResponseStatusException {
    public VesselfinderApiException(HttpStatus status, String message) {
        super(status, message);
    }

    public VesselfinderApiException() {
        super(HttpStatus.NOT_FOUND, "Vessel not found");
    }
}
