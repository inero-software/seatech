package pl.inero.seatech.imomanagement.multipleentrylist.boundary.controlles;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.inero.seatech.imomanagement.ImoListItem;
import pl.inero.seatech.imomanagement.multipleentrylist.boundary.services.MultipleEntryListService;
import pl.inero.seatech.imomanagement.multipleentrylist.entity.MultipleEntryListItem;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/multiple-entry-list")
public class MultipleEntryListController {
    private final MultipleEntryListService multipleEntryListService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<Void> addToMultipleEntryList(@RequestBody ImoListItem imoListItem) {
        multipleEntryListService.add(imoListItem);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/{imo}")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> removeFromMultipleEntryList(@PathVariable String imo) {
        multipleEntryListService.remove(imo);
        return ResponseEntity.ok().build();
    }

    @GetMapping()
    public ResponseEntity<List<MultipleEntryListItem>> getMultipleEntryList() {
        return ResponseEntity.ok(multipleEntryListService.getAll());
    }
}
