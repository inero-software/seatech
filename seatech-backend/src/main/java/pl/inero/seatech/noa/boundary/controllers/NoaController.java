package pl.inero.seatech.noa.boundary.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pl.inero.seatech.noa.boundary.controllers.dto.*;
import pl.inero.seatech.noa.boundary.services.NoaService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/noa")
@RequiredArgsConstructor
public class NoaController {
    private final NoaService noaService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<Void> createNoa(
            @Valid @RequestPart("noa") NoaDTO data,
            @RequestPart(value = "files", required = false) List<MultipartFile> files,
            @RequestPart(value = "screenshot", required = false) MultipartFile screenshot) {
        noaService.createNoa(data, files, screenshot);
        return ResponseEntity.ok().build();
    }

    @PutMapping(value = "/{bid}/{entryBid}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> updateNoa(
            @PathVariable UUID entryBid,
            @Valid @RequestPart("noa") NoaDTO data,
            @RequestPart(value = "files", required = false) List<MultipartFile> files,
            @RequestPart(value = "screenshot", required = false) MultipartFile screenshot) {
        noaService.updateNoa(data, entryBid, files, screenshot);
        return ResponseEntity.ok().build();
    }

    @PutMapping(value = "/{bid}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> addEntryToNoa(
            @PathVariable UUID bid,
            @Valid @RequestPart("noa") NoaDTO data,
            @RequestPart(value = "files", required = false) List<MultipartFile> files,
            @RequestPart(value = "mapScreenshot", required = false) MultipartFile mapScreenshot) {
        noaService.addEntryToNoa(bid, data, files, mapScreenshot);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/state/{bid}/{entryBid}")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> changeState(@PathVariable UUID bid, @PathVariable UUID entryBid, @RequestBody String state) {
        noaService.changeState(bid, entryBid, state);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/list")
    public ResponseEntity<NoasWrapper> list(@Valid NoaCriteriaDTO filter) {
        return ResponseEntity.ok().body(noaService.getNoaList(filter));
    }

    @GetMapping("/{bid}")
    public ResponseEntity<NoaWithChanges> getNoa(@PathVariable UUID bid) {
        return ResponseEntity.ok().body(noaService.getNoaRequestWithChanges(bid));
    }

    @PatchMapping(value = "/state/reject/{entryBid}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> reject(@PathVariable UUID entryBid, @Valid @RequestPart("noa") NoaDTO data, @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        noaService.rejectNoa(data, entryBid, files);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/issuer/{noaBid}/{entryBid}")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> changeIssuer(@PathVariable UUID noaBid, @PathVariable UUID entryBid, @RequestBody String issuerId) {
        noaService.changeIssuer(noaBid, entryBid, issuerId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{bid}")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> removeNoa(@PathVariable UUID bid) {
        noaService.removeNoa(bid);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/port-codes/search")
    public List<PortCodeDTO> searchPortCodes(@RequestParam("name") String name) {
        return noaService.searchPortCodes(name);
    }
}
