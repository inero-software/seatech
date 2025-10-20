package pl.inero.seatech.noa.boundary.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NoaWithChanges {
    private NoaDTO noa;
    private NoaDTO previousVersion;
}
