package pl.inero.seatech.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EtdConfig {
    private boolean defaultEtd;
    private int defaultEtdPlusDays;
    private boolean defaultEtdTimeRelative;
    private int defaultEtdHour;
    private int defaultEtdMinute;
}
