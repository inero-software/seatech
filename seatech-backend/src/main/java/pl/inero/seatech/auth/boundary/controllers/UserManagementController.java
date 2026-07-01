package pl.inero.seatech.auth.boundary.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.inero.seatech.auth.boundary.controllers.dto.UserDTO;
import pl.inero.seatech.auth.boundary.services.UserDataService;

import java.util.List;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserManagementController {
    private final UserDataService userDataService;

    @GetMapping
    public ResponseEntity<List<UserDTO>> getUsers() {
        return ResponseEntity.ok().body(userDataService.getUsers());
    }

    @GetMapping("/issuers")
    public ResponseEntity<List<UserDTO>> getPotentialIssuers() {
        return ResponseEntity.ok().body(userDataService.getPotentialIssuers());
    }

    @PutMapping("/{bid}/enable")
    public ResponseEntity<Void> enableUser(@PathVariable String bid, @RequestBody boolean enabled) {
        userDataService.enableUser(bid, enabled);
        return ResponseEntity.ok().build();
    }

    @PostMapping
    public ResponseEntity<Void> createUser(@RequestBody UserDTO userDTO) {
        userDataService.createUser(userDTO);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{bid}")
    public ResponseEntity<Void> updateUser(@PathVariable String bid, @RequestBody UserDTO userDTO) {
        userDataService.updateUser(bid, userDTO);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{bid}")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> deleteUser(@PathVariable("bid") String bid) {
        userDataService.deleteUser(bid);
        return ResponseEntity.ok().build();
    }
}
