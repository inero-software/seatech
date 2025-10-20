package pl.inero.seatech.constants.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import pl.inero.seatech.auth.entity.Roles;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.constants.boundary.controllers.dto.ConstantsDTO;
import pl.inero.seatech.constants.boundary.controllers.dto.EnumDTO;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.costtype.entity.CostTypeTag;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaSortBy;
import pl.inero.seatech.noa.entity.CargoOperations;
import pl.inero.seatech.noa.entity.NoaState;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ConstantsService {
    private final AppProperties appProperties;

    public EnumDTO getEnums() {
        return EnumDTO.builder()
                .costCategory(enumNames(CostCategory.class))
                .costTypeTag(enumNames(CostTypeTag.class))
                .noaSortBy(enumNames(NoaSortBy.class))
                .sortDirection(enumNames(Sort.Direction.class))
                .cargoOperations(enumNames(CargoOperations.class))
                .noaState(enumNames(NoaState.class))
                .role(rolesList())
                .build();
    }

    private List<String> enumNames(Class<? extends Enum<?>> enumClass) {
        return Arrays.stream(enumClass.getEnumConstants())
                .map(Enum::name)
                .toList();
    }

    private List<String> rolesList() {
        return List.of(
                Roles.ADMIN,
                Roles.PORT_CONTROLLER,
                Roles.PORT_COORDINATOR,
                Roles.SHIP_ADMIN,
                Roles.SHIPPING_AGENT,
                Roles.VIEWER
        );
    }

    public ConstantsDTO getInfo() {
        return ConstantsDTO.builder()
                .portContactEmail(appProperties.getPortContactEmail())
                .build();
    }
}
