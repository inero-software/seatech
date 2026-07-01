package pl.inero.seatech.constants.boundary.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.inero.seatech.constants.boundary.controllers.dto.ServerConfig;
import pl.inero.seatech.constants.boundary.controllers.dto.EnumDTO;
import pl.inero.seatech.constants.service.ConstantsService;

@RestController
@RequestMapping("/constants")
@RequiredArgsConstructor
public class ConstantsController {
    private final ConstantsService constantsService;

    @GetMapping("/enums")
    public ResponseEntity<EnumDTO> getEnums() {
        return ResponseEntity.ok(constantsService.getEnums());
    }

    @GetMapping("/config")
    public ResponseEntity<ServerConfig> getServerConfig() {
        return ResponseEntity.ok(constantsService.getServerConfig());
    }
}
