package pl.inero.seatech.quay.boundary.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.inero.seatech.noa.boundary.controllers.dto.EntryDTO;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaDTO;
import pl.inero.seatech.noa.boundary.services.NoaService;
import pl.inero.seatech.quay.boundary.controllers.dto.QuayBollardAvailabilityDTO;
import pl.inero.seatech.quay.boundary.controllers.dto.QuayDTO;
import pl.inero.seatech.quay.boundary.services.QuayService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/quay")
@RequiredArgsConstructor
public class QuayController {
    private final QuayService quayService;
    private final NoaService noaService;

    @GetMapping("/{quayBid}/occupancy")
    public List<NoaDTO> getBollardOccupancy(
            @PathVariable UUID quayBid,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        return noaService.getBollardOccupancy(quayBid, startDate, endDate);
    }

    @PostMapping("/available-quays")
    public QuayBollardAvailabilityDTO getAvailableQuays(@RequestBody EntryDTO entryDTO) {
        return quayService.getAvailableQuaysAndBollards(entryDTO);
    }

    @GetMapping
    public ResponseEntity<List<QuayDTO>> getQuays() {
        return ResponseEntity.ok(quayService.getQuays());
    }
}
