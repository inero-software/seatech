package pl.inero.seatech.admin.boundary.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<Void> delete() {
        adminService.deleteAllNoas();
        return ResponseEntity.ok().build();
    }

    @PostMapping("/generate-noas")
    public ResponseEntity<Void> generate(@Valid @RequestBody GenerateNoasDTO generateNoasDTO) {
        adminService.generate(generateNoasDTO);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/simulate-ais-event")
    public ResponseEntity<Void> simulate(@RequestBody PortCallDTO portCall) {
        noaService.handlePortCall(portCall);
        return ResponseEntity.ok().build();
    }

}
