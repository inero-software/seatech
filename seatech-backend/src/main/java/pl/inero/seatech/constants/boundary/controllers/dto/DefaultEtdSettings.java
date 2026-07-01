package pl.inero.seatech.constants.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DefaultEtdSettings {
    private int plusDays;
    private boolean timeRelative;
    private int hour;
    private int minute;
}
