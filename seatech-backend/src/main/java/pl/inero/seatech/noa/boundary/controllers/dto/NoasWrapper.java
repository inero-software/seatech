package pl.inero.seatech.noa.boundary.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
public class NoasWrapper {
    private Long totalElements;
    private List<NoaDTO> content;
}
