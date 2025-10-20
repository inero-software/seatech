package pl.inero.seatech.costtype.boundary.controllers.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import pl.inero.seatech.costtype.control.validators.MeaningfulEdit;

import java.util.List;
import java.util.UUID;

@Data
@MeaningfulEdit
@AllArgsConstructor
@Builder
public class CostTypeEditDTO {
    @NotNull
    UUID bid;

    List<String> quayBids;

    @Valid
    PlannedPriceUpdateDTO priceUpdate;

    private ShippingDueRulesDTO rules;
}
