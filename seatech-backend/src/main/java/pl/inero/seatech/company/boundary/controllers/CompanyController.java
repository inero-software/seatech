package pl.inero.seatech.company.boundary.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.inero.seatech.company.boundary.controllers.dto.CompanyRequest;
import pl.inero.seatech.company.boundary.services.CompanyService;
import pl.inero.seatech.company.boundary.controllers.dto.CompanyDTO;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/company")
@RequiredArgsConstructor
public class CompanyController {
    private final CompanyService companyService;

    @GetMapping
    public List<CompanyDTO> getCompanies() {
        return companyService.getCompanies();
    }

    @DeleteMapping("/{bid}")
    public ResponseEntity<String> deleteCompany(@PathVariable UUID bid) {
        companyService.deleteCompany(bid);
        return ResponseEntity.ok().build();
    }

    @PostMapping
    public ResponseEntity<String> createCompany(@RequestBody CompanyRequest request) {
        companyService.createCompany(request.name(), request.emailAddress());
        return ResponseEntity.ok().build();
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> updateCompany(@RequestBody CompanyDTO request) {
        companyService.updateCompany(request);
        return ResponseEntity.ok().build();
    }
}
