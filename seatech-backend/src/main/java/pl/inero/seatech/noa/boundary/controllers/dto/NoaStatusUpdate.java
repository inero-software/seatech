package pl.inero.seatech.noa.boundary.controllers.dto;

import lombok.Builder;
import org.springframework.context.MessageSource;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.NoaState;
import pl.inero.seatech.notifications.entity.Notification;

import java.util.Locale;
import java.util.UUID;

import static pl.inero.seatech.commons.utils.MessageUtils.translateSubstrings;

@Builder
public record NoaStatusUpdate(Integer id, String message, UUID noaBid, String berthNumber, NoaState state) {
    public static NoaStatusUpdate fromNotification(Notification notification, MessageSource messageSource, Locale locale) {
        String translatedMessage = translateSubstrings(notification.getMessage(), locale, messageSource);
        return NoaStatusUpdate.builder()
                .id(notification.getId())
                .message(translatedMessage)
                .noaBid(SafeAccess.getOrNull(notification.getNoa(), Noa::getBid))
                .berthNumber(SafeAccess.getOrNull(notification.getNoa(), Noa::getBerthNumber))
                .state(notification.getState())
                .build();
    }
}
