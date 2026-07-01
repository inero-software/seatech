package pl.inero.seatech.vesselfinderapi.boundary.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.inero.seatech.noa.control.validators.Imo;
import pl.inero.seatech.vesselfinderapi.boundary.dto.VesselDetailsDTO;
import pl.inero.seatech.vesselfinderapi.boundary.services.VesselfinderApiService;

@RestController
@RequestMapping("/imo")
@RequiredArgsConstructor
public class ImoController {
    private final VesselfinderApiService vesselfinderApiService;

    @GetMapping
    public VesselDetailsDTO getImo(@RequestParam @Imo String imo, @RequestParam boolean vesselfinderOnly) {
        return vesselfinderApiService.getVesselDetails(imo, vesselfinderOnly);
    }
}
