package pl.inero.seatech.quay.boundary.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuayBollardAvailabilityDTO {
    private List<Integer> bollards;
    private List<QuayDTO> quays;
}
