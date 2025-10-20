package pl.inero.seatech.noa.boundary.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.inero.seatech.noa.boundary.controllers.dto.*;
import pl.inero.seatech.noa.boundary.services.NoaService;

import java.util.UUID;

@RestController
@RequestMapping("/noa")
@RequiredArgsConstructor
public class NoaController {
    private final NoaService noaService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void createNoa(@Valid @RequestBody NoaDTO data) {
        noaService.createNoa(data);
    }

    @PutMapping("/{bid}/{entryBid}")
    @ResponseStatus(HttpStatus.OK)
    public void updateNoa(@PathVariable UUID entryBid, @Valid @RequestBody NoaDTO data) {
        noaService.updateNoa(data, entryBid);
    }

    @PutMapping("/{bid}")
    @ResponseStatus(HttpStatus.OK)
    public void addEntryToNoa(@PathVariable UUID bid, @Valid @RequestBody NoaDTO data) {
        noaService.addEntryToNoa(bid, data);
    }

    @PatchMapping("/state/{bid}/{entryBid}")
    @ResponseStatus(HttpStatus.OK)
    public void changeState(@PathVariable UUID bid, @PathVariable UUID entryBid, @RequestBody String state) {
        noaService.changeState(bid, entryBid, state);
    }

    @GetMapping("/list")
    public ResponseEntity<NoasWrapper> list(@Valid NoaCriteriaDTO filter) {
        return ResponseEntity.ok().body(noaService.getNoaList(filter));
    }

    @GetMapping("/{bid}")
    public ResponseEntity<NoaWithChanges> getNoa(@PathVariable UUID bid) {
        return ResponseEntity.ok().body(noaService.getNoaRequestWithChanges(bid));
    }

    @PatchMapping("/state/reject/{entryBid}")
    @ResponseStatus(HttpStatus.OK)
    public void reject(@PathVariable UUID entryBid, @Valid @RequestBody NoaDTO data) {
        noaService.rejectNoa(data, entryBid);
    }

    @PatchMapping("/issuer/{noaBid}/{entryBid}")
    @ResponseStatus(HttpStatus.OK)
    public void changeIssuer(@PathVariable UUID noaBid, @PathVariable UUID entryBid, @RequestBody String issuerId) {
        noaService.changeIssuer(noaBid, entryBid, issuerId);
    }

    @DeleteMapping("/{bid}")
    @ResponseStatus(HttpStatus.OK)
    public void removeNoa(@PathVariable UUID bid) {
        noaService.removeNoa(bid);
    }
}
