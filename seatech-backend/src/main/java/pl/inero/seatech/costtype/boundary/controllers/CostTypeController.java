package pl.inero.seatech.costtype.boundary.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.inero.seatech.costtype.boundary.controllers.dto.*;
import pl.inero.seatech.costtype.boundary.services.CostTypeService;
import pl.inero.seatech.costtype.entity.CostCategory;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/cost-type")
@RequiredArgsConstructor
public class CostTypeController {
    private final CostTypeService costTypeService;

    @GetMapping
    public List<CostTypeDTO> getCostType(@RequestParam(required = false) CostCategory category, @RequestParam(required = false) String locale, @RequestParam boolean excludeDisabled, @RequestParam(required = false) UUID noaBid) {
        // if excludeDisabled is true and noaBid is not null, then returned cost types include all enabled cost types,
        // and the disabled ones that are already assigned to the noa
        return costTypeService.getCostTypes(category, locale, excludeDisabled, noaBid);
    }

    @PutMapping
    public void updateCostTypes(@Valid @RequestBody List<CostTypeEditDTO> edits) {
        costTypeService.updateCostTypes(edits);
    }

    @GetMapping("/{bid}/translations")
    @ResponseStatus(HttpStatus.OK)
    public List<TranslationDTO> getCostTypeTranslations(@PathVariable UUID bid) {
        return costTypeService.getCostTypeTranslations(bid);
    }

    @PutMapping("/{bid}/translations")
    @ResponseStatus(HttpStatus.OK)
    public void updateCostTypeTranslations(@PathVariable UUID bid, @Valid @RequestBody List<TranslationDTO> translations) {
        costTypeService.updateCostTypeTranslations(bid, translations);
    }

    @PostMapping()
    @ResponseStatus(HttpStatus.CREATED)
    public void createCostType(@Valid @RequestBody CostTypeCreationDTO dto) {
        costTypeService.createCostType(dto);
    }

    @PostMapping("/{bid}/disable")
    @ResponseStatus(HttpStatus.OK)
    public void disableCostType(@PathVariable UUID bid) {
        costTypeService.disableCostType(bid);
    }

    @PostMapping("/order")
    @ResponseStatus(HttpStatus.OK)
    public void orderCostTypes(@RequestBody List<UUID> uuids) {
        costTypeService.orderCostTypes(uuids);
    }

    @GetMapping("/units")
    @ResponseStatus(HttpStatus.OK)
    public List<UnitDTO> getUnits() {
        return costTypeService.getUnits();
    }
}
