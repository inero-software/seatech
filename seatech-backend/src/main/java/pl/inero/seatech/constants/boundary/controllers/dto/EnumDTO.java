package pl.inero.seatech.constants.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class EnumDTO {
    private List<String> costCategory;
    private List<String> costTypeTag;
    private List<String> noaSortBy;
    private List<String> sortDirection;
    private List<String> cargoOperations;
    private List<String> shipType;
    private List<String> noaState;
    private List<String> role;
    private List<String> exportColumn;
}
