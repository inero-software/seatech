package pl.inero.seatech.imomanagement.ignorelist.boundary.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.inero.seatech.imomanagement.ImoListItem;
import pl.inero.seatech.imomanagement.ignorelist.boundary.services.IgnorelistService;
import pl.inero.seatech.imomanagement.ignorelist.entity.IgnorelistItem;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/ignorelist")
public class IgnorelistController {
    private final IgnorelistService ignorelistService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void addToIgnorelist(@RequestBody ImoListItem imoListItem) {
        ignorelistService.add(imoListItem);
    }

    @DeleteMapping("/{imo}")
    @ResponseStatus(HttpStatus.OK)
    public void removeFromIgnorelist(@PathVariable String imo) {
        ignorelistService.remove(imo);
    }

    @GetMapping()
    public ResponseEntity<List<IgnorelistItem>> getIgnorelist() {
        return ResponseEntity.ok(ignorelistService.getAll());
    }
}

