package pl.inero.seatech.noa.boundary.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NoaWithChanges {
    private NoaDTO noa;
    private NoaDTO previousVersion;
    private boolean hasSystemChanges;
    private List<ZonedDateTime> unusedAisDepartureTimes;
}
