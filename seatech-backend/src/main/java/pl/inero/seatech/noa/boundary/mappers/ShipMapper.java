package pl.inero.seatech.noa.boundary.mappers;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.noa.boundary.controllers.dto.ShipDTO;
import pl.inero.seatech.noa.boundary.exceptions.NoaException;
import pl.inero.seatech.noa.control.repositories.ShipTypeRepository;
import pl.inero.seatech.noa.entity.Ship;
import pl.inero.seatech.noa.entity.ShipType;

@Component
public class ShipMapper extends UniformDTOEntityMapper<Ship, ShipDTO, Void> {

    private final ShipTypeRepository shipTypeRepository;

    public ShipMapper(ShipTypeRepository shipTypeRepository) {
        super();
        this.shipTypeRepository = shipTypeRepository;
    }

    @Override
    public ShipDTO mapToDTO(Ship entity, Void context) {
        if (entity == null) {
            return null;
        }
        return ShipDTO.builder()
                .imo(entity.getImo())
                .name(entity.getName())
                .owner(entity.getOwner())
                .shipType(SafeAccess.getOrNull(entity.getShipType(), ShipType::getValue))
                .shipTypeOther(entity.getShipTypeOther())
                .nationalityCode(entity.getNationalityCode())
                .callSign(entity.getCallSign())
                .grossTonnage(entity.getGrossTonnage())
                .netTonnage(entity.getNetTonnage())
                .deadweight(entity.getDeadweight())
                .length(entity.getLength())
                .build();
    }

    @Override
    protected Ship mapToEntity(ShipDTO dto, Void context) {
        ShipType shipType = shipTypeRepository.findByValue(dto.getShipType());
        if (shipType == null) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Invalid ship type: " + dto.getShipType());
        }

        var ship = new Ship();
        ship.setImo(dto.getImo());
        ship.setName(dto.getName());
        ship.setOwner(dto.getOwner());
        ship.setShipType(shipType);
        ship.setShipTypeOther(dto.getShipTypeOther());
        ship.setNationalityCode(dto.getNationalityCode());
        ship.setCallSign(dto.getCallSign());
        ship.setGrossTonnage(dto.getGrossTonnage());
        ship.setNetTonnage(dto.getNetTonnage());
        ship.setDeadweight(dto.getDeadweight());
        ship.setLength(dto.getLength());
        return ship;
    }
}
