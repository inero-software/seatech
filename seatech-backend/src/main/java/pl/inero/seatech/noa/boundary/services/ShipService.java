package pl.inero.seatech.noa.boundary.services;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import pl.inero.seatech.noa.boundary.controllers.dto.ShipDTO;
import pl.inero.seatech.noa.boundary.mappers.ShipMapper;
import pl.inero.seatech.noa.control.repositories.ShipRepository;
import pl.inero.seatech.noa.entity.Ship;

@Service
@RequiredArgsConstructor
public class ShipService {
    private final ShipRepository shipRepository;
    private final ShipMapper shipMapper;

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
        BeanUtils.copyProperties(dto, ship);
        shipRepository.save(ship);
    }
}
