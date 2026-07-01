package pl.inero.seatech.notifications.utils;

import org.jetbrains.annotations.NotNull;
import pl.inero.seatech.noa.entity.Noa;

public class NoaNotificationMessageUtil {
    public static String prepareNotificationMessage(Noa noa, String... notificationMessage) {
        if (noa != null) {
            return addVesselNameAndImoToMessage(String.join(" ", notificationMessage), noa);
        } else {
            return String.join(" ", notificationMessage);
        }
    }

    public static String prepareNotificationMessage(String imo, String... notificationMessage) {
        if (imo != null) {
            return String.join(" ", "IMO", imo, String.join(" ", notificationMessage));
        } else {
            return String.join(" ", notificationMessage);
        }
    }

    @NotNull
    private static String addVesselNameAndImoToMessage(String message, Noa noa) {
        String vesselName = (noa.getShip() != null && noa.getShip().getName() != null) ? noa.getShip().getName() + ", " : "";
        String imo = noa.getShip() != null ? "IMO: " + noa.getShip().getImo() : "";
        message = vesselName + imo + "\n" + message;
        return message;
    }
}
