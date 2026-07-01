package pl.inero.seatech.noa.boundary.services;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.noa.boundary.controllers.dto.ShipDTO;
import pl.inero.seatech.noa.boundary.exceptions.NoaException;
import pl.inero.seatech.noa.boundary.mappers.ShipMapper;
import pl.inero.seatech.noa.control.repositories.ShipRepository;
import pl.inero.seatech.noa.control.repositories.ShipTypeRepository;
import pl.inero.seatech.noa.entity.Ship;
import pl.inero.seatech.noa.entity.ShipType;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShipService {
    private static final int MAX_UNUSED_DEPARTURE_TIMES = 20;
    private static final int DEPARTURE_TIME_MATCH_THRESHOLD_SECONDS = 60 * 5; // 5 minutes

    private final ShipRepository shipRepository;
    private final ShipMapper shipMapper;
    private final ShipTypeRepository shipTypeRepository;
    private final AppProperties appProperties;

    public Ship getOrCreate(@NotNull ShipDTO dto) {
        return shipRepository.findByImo(dto.getImo())
                .map(ship -> {
                    // todo: check later all cases
                    updateShip(ship, dto);
                    return ship;
                })
                .orElseGet(() -> shipRepository.save(shipMapper.mapToEntity(dto)));
    }

    public Ship getOrCreate(@NotNull String imo) {
        return shipRepository.findByImo(imo)
                .orElseGet(() -> {
                    Ship ship = new Ship();
                    ship.setImo(imo);
                    shipRepository.save(ship);
                    return ship;
                });
    }

    public void updateShip(@NotNull Ship ship, @NotNull ShipDTO dto) {
        ShipType shipType = shipTypeRepository.findByValue(dto.getShipType());
        if (shipType == null) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Invalid ship type: " + dto.getShipType());
        }
        BeanUtils.copyProperties(dto, ship, "imo");
        ship.setShipType(shipType);
        shipRepository.save(ship);
    }

    public void addUnusedDepartureTime(LocalDateTime departureTime, String imo) {
        addUnusedDepartureTime(departureTime, getOrCreate(imo));
    }

    public void addUnusedDepartureTime(LocalDateTime departureTime, Ship ship) {
        if (ship.getUnusedAisDepartureTimes() == null) {
            ship.setUnusedAisDepartureTimes(new ArrayList<>());
        }

        if (ship.getUnusedAisDepartureTimes().size() >= MAX_UNUSED_DEPARTURE_TIMES) {
            // The list is fetched with @OrderBy("DESC"), so the last element is the oldest one
            ship.getUnusedAisDepartureTimes().removeLast();
        }

        ship.getUnusedAisDepartureTimes().addFirst(departureTime);
        shipRepository.save(ship);
    }

    public void tryRemoveUnusedDepartureTime(Ship ship, ZonedDateTime departureTime) {
        if (departureTime == null) {
            return;
        }
        LocalDateTime localDepartureTime = DateUtils.zonedToLocal(departureTime, appProperties.getPortTimezoneId());
        tryRemoveUnusedDepartureTime(ship, localDepartureTime);
    }

    public void tryRemoveUnusedDepartureTime(Ship ship, LocalDateTime departureTime) {
        if (departureTime == null || ship == null || ship.getUnusedAisDepartureTimes() == null) {
            return;
        }

        LocalDateTime closest = ship.getUnusedAisDepartureTimes().stream()
                .min(Comparator.comparingLong(d -> Math.abs(d.until(departureTime, ChronoUnit.SECONDS))))
                .orElse(null);

        if (closest != null && Math.abs(closest.until(departureTime, ChronoUnit.SECONDS)) <= DEPARTURE_TIME_MATCH_THRESHOLD_SECONDS) {
            ship.getUnusedAisDepartureTimes().remove(closest);
            shipRepository.save(ship);
        }
    }

    public List<ZonedDateTime> getUnusedDepartureTimes(Ship ship) {
        if (ship.getUnusedAisDepartureTimes() == null) {
            return List.of();
        }
        return ship.getUnusedAisDepartureTimes().stream()
                .map(d -> DateUtils.localToZoned(d, appProperties.getPortTimezoneId()))
                .toList();
    }
}
