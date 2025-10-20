package pl.inero.seatech.admin.boundary.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import pl.inero.seatech.admin.boundary.controllers.dto.GenerateNoasDTO;
import pl.inero.seatech.admin.boundary.services.AdminService;
import pl.inero.seatech.noa.boundary.services.NoaService;
import pl.inero.seatech.vesselfinderapi.boundary.dto.PortCallDTO;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {
    private final AdminService adminService;
    private final NoaService noaService;

    @DeleteMapping("/delete-noas")
    public void delete() {
        adminService.deleteAllNoas();
    }

    @PostMapping("/generate-noas")
    public void generate(@Valid @RequestBody GenerateNoasDTO generateNoasDTO) {
        adminService.generate(generateNoasDTO);
    }

    @PostMapping("/simulate-ais-event")
    public void simulate(@RequestBody PortCallDTO portCall) {
        noaService.handlePortCall(portCall);
    }

}
