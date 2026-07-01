package pl.inero.seatech.imomanagement.blacklist.boundary.controlles;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.inero.seatech.imomanagement.ImoListItem;
import pl.inero.seatech.imomanagement.blacklist.boundary.services.BlacklistService;
import pl.inero.seatech.imomanagement.blacklist.entity.BlacklistItem;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/blacklist")
public class BlacklistController {
    private final BlacklistService blacklistService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<Void> addToBlacklist(@RequestBody ImoListItem imoListItem) {
        blacklistService.add(imoListItem);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/{imo}")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> removeFromBlacklist(@PathVariable String imo) {
        blacklistService.remove(imo);
        return ResponseEntity.ok().build();
    }

    @GetMapping()
    public ResponseEntity<List<BlacklistItem>> getBlacklist() {
        return ResponseEntity.ok(blacklistService.getAll());
    }
}
