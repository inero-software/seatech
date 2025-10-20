package pl.inero.seatech.company.boundary.services;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import pl.inero.seatech.TestsConfig;
import pl.inero.seatech.auth.control.repositories.UserDataRepository;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.company.boundary.controllers.dto.CompanyRequest;
import pl.inero.seatech.company.boundary.exceptions.CompanyException;
import pl.inero.seatech.company.control.repositories.CompanyRepository;
import pl.inero.seatech.company.entity.Company;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@SpringBootTest
@Import(TestsConfig.class)
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
public class CompanyServiceTest {
    @Autowired
    private CompanyService companyService;
    @Autowired
    private UserDataRepository userDataRepository;
    @Autowired
    private CompanyRepository companyRepository;

    @Test
    void givenCompanyRequest_whenCreateCompany_thenCompanyReturned() throws CompanyException {
        // given
        CompanyRequest request = new CompanyRequest("Some Test Company inc.", "address@company");

        // when
        Company company = companyService.createCompany(request.name(), request.emailAddress());

        // then
        assertThat(company).isNotNull();
        assertThat(company.getName()).isEqualTo(request.name());

        // cleanup
        companyRepository.delete(company);
    }

    @Test
    void givenCompanyWithUsers_whenDeleteCompany_thenExceptionThrown() throws CompanyException {
        // given
        CompanyRequest request = new CompanyRequest("Some Test Company inc.", "address@company");
        Company company = companyService.createCompany(request.name(), request.emailAddress());

        UserData userData = new UserData(UUID.randomUUID(), company);
        userDataRepository.save(userData);

        // when
        Throwable throwable = catchThrowable(() -> companyService.deleteCompany(company.getBid()));

        // then
        assertThat(throwable).isInstanceOf(CompanyException.class);

        // cleanup
        userDataRepository.delete(userData);
        companyRepository.delete(company);
    }
}
