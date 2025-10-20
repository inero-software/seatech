package pl.inero.seatech.noa.boundary.mappers;

import org.springframework.stereotype.Component;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.noa.boundary.controllers.dto.ShipDTO;
import pl.inero.seatech.noa.entity.Ship;

@Component
public class ShipMapper extends UniformDTOEntityMapper<Ship, ShipDTO, Void> {

    @Override
    public ShipDTO mapToDTO(Ship entity, Void context) {
        if (entity == null) {
            return null;
        }
        return ShipDTO.builder()
                .imo(entity.getImo())
                .name(entity.getName())
                .owner(entity.getOwner())
                .shipType(entity.getShipType())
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
        var ship = new Ship();
        ship.setImo(dto.getImo());
        ship.setName(dto.getName());
        ship.setOwner(dto.getOwner());
        ship.setShipType(dto.getShipType());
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
