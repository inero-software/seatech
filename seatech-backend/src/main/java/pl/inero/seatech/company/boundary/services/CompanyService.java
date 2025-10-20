package pl.inero.seatech.company.boundary.services;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pl.inero.seatech.auth.boundary.services.UserDataService;
import pl.inero.seatech.company.boundary.controllers.dto.CompanyDTO;
import pl.inero.seatech.company.boundary.exceptions.CompanyException;
import pl.inero.seatech.company.control.repositories.CompanyRepository;
import pl.inero.seatech.company.entity.Company;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompanyService {
    private final UserDataService userDataService;
    private final CompanyRepository companyRepository;

    public Company getCompany(int id) {
        return companyRepository.findById(id).orElse(null);
    }

    public Company getCompanyByBid(UUID bid) {
        return companyRepository.findByBid(bid).orElse(null);
    }

    public List<CompanyDTO> getCompanies() {
        return companyRepository.findAll()
                .stream()
                .map(company -> new CompanyDTO(company.getBid(), company.getName(), company.getEmailAddress()))
                .toList();
    }

    public void deleteCompany(UUID bid) throws CompanyException {
        var company = companyRepository.findByBid(bid)
                .orElseThrow(() -> new EntityNotFoundException("Company not found"));

        if (!userDataService.isCompanyEmpty(company)) {
            throw new CompanyException(HttpStatus.BAD_REQUEST, "Cannot delete company with users");
        }

        companyRepository.delete(company);
    }

    public Company createCompany(String name, String emailAddress) {
        Company company = new Company(name, emailAddress);
        companyRepository.save(company);
        return company;
    }

    public void updateCompany(CompanyDTO request) {
        Company company = companyRepository.findByBid(request.bid())
                .orElseThrow(() -> new CompanyException(HttpStatus.NOT_FOUND, "Company not found"));

        company.setName(request.name());
        company.setEmailAddress(request.emailAddress());

        companyRepository.save(company);
    }
}
