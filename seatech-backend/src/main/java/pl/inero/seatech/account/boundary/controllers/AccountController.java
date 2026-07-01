package pl.inero.seatech.account.boundary.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.inero.commons.auth.boundary.keycloak.dto.KeycloakUserProfileDTO;
import pl.inero.seatech.account.boundary.services.AccountService;

@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accountService;

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> updateCurrentUserData(@RequestBody KeycloakUserProfileDTO userData) {
        accountService.updateCurrentUserData(userData);
        return ResponseEntity.ok().build();
    }
}
