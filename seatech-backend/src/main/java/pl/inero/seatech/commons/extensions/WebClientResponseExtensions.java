package pl.inero.seatech.commons.extensions;


import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.springframework.http.HttpHeaders.LOCATION;

/**
 * Class for WebClient response extension methods
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class WebClientResponseExtensions {

    /**
     * extension method to get the id of the created object generated from the keycloak API
     */
    public static String getCreatedObjectId(ResponseEntity<Void> responseEntity) {
        if (responseEntity != null && responseEntity.getStatusCode() == HttpStatus.CREATED) {
            final List<String> locationHeaders = responseEntity.getHeaders().get(LOCATION);

            assert locationHeaders != null;
            final String location = locationHeaders.getFirst();
            return extractIdFromLocation(location);
        }

        return null;
    }

    private static String extractIdFromLocation(String location) {
        int userId = location.lastIndexOf("/") + 1;
        return location.substring(userId);
    }
}
