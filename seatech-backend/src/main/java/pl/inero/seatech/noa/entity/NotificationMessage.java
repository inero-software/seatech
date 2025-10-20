package pl.inero.seatech.noa.entity;

import lombok.Getter;

@Getter
public enum NotificationMessage {
    NOTIFICATION_SUBMITTED("notification.message.submitted"),
    NOTIFICATION_CONFIRMATION("notification.message.confirmation"),
    NOTIFICATION_REJECTION("notification.message.rejection"),
    NOTIFICATION_EDIT("notification.message.edit"),
    NOTIFICATION_VERIFIED("notification.message.verified"),
    NOTIFICATION_NO_CONFIRMED_NOA("notification.message.no_confirmed_noa"),
    NOTIFICATION_MANY_ARRIVALS("notification.message.many_arrivals"),
    NOTIFICATION_NO_PLANNED("notification.message.no_planned"),
    NOTIFICATION_MANY_DEPARTURES("notification.message.many_departures"),
    NOTIFICATION_NOTICED_ABT_DEPARTURE("notification.message.noticed_abt_departure"),
    NOTIFICATION_CANCELLED("notification.message.cancelled"),
    NOTIFICATION_COMPLETED("notification.message.completed"),
    NOTIFICATION_NOA_ASSIGNED("notification.message.noa_assigned");

    private final String messageKey;

    NotificationMessage(String messageKey) {
        this.messageKey = messageKey;
    }
}
