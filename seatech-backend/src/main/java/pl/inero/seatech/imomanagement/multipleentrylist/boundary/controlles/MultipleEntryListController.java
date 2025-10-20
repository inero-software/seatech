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
    public void addToMultipleEntryList(@RequestBody ImoListItem imoListItem) {
        multipleEntryListService.add(imoListItem);
    }

    @DeleteMapping("/{imo}")
    @ResponseStatus(HttpStatus.OK)
    public void removeFromMultipleEntryList(@PathVariable String imo) {
        multipleEntryListService.remove(imo);
    }

    @GetMapping()
    public ResponseEntity<List<MultipleEntryListItem>> getMultipleEntryList() {
        return ResponseEntity.ok(multipleEntryListService.getAll());
    }
}
