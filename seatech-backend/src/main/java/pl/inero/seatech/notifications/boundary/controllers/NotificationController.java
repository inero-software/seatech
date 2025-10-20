package pl.inero.seatech.notifications.boundary.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaStatusUpdate;
import pl.inero.seatech.notifications.boundary.services.NotificationService;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<List<NoaStatusUpdate>> getNotificationsForCurrentUser() {
        return ResponseEntity.ok().body(notificationService.getNotificationsForCurrentUser());
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> markNotificationAsRead(@PathVariable Integer id) {
        notificationService.markNotificationAsRead(id);
        return ResponseEntity.ok().build();
    }
}
