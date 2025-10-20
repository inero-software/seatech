package pl.inero.seatech.quay.boundary.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@NoArgsConstructor
@Builder
@AllArgsConstructor
public class QuayDTO {
    private String name;
    private UUID bid;
    private Integer bollardsFrom;
    private Integer bollardsTo;
    private BigDecimal depth;
}
