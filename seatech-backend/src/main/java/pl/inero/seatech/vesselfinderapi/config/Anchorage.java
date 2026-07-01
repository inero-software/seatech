package pl.inero.seatech.vesselfinderapi.config;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public enum Anchorage {
    EXCLUDE(0),
    INCLUDE(1),
    ONLY(2);

    private final int apiParamValue;
}