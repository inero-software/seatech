package pl.inero.seatech.noa.boundary.services;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.test.annotation.DirtiesContext;
import pl.inero.seatech.TestsConfig;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaCriteriaDTO;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaSortBy;
import pl.inero.seatech.noa.control.repositories.CargoOperationsRepository;
import pl.inero.seatech.noa.control.repositories.NoaRepository;
import pl.inero.seatech.noa.control.repositories.ShipTypeRepository;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.NoaState;
import pl.inero.seatech.util.TestDataInitializer;

import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestsConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
public class NoaFilterServiceTest {
    @Autowired
    private NoaFilterService noaFilterService;

    @BeforeAll
    public static void setup(@Autowired NoaService noaService, @Autowired CargoOperationsRepository cargoOperationsRepository, @Autowired ShipTypeRepository shipTypeRepository) {
        TestDataInitializer.initializeNoaDtos(cargoOperationsRepository.findAll(), shipTypeRepository.findAll())
                .forEach(noaService::createNoa);
    }

    @AfterAll
    public static void cleanup(@Autowired NoaRepository noaRepository) {
        noaRepository.deleteAll();
    }

    @Test
    public void givenFilter_whenSelectAll_thenGetAll() {
        // given
        NoaCriteriaDTO filter = NoaCriteriaDTO.builder()
                .dateFrom(ZonedDateTime.now().minusDays(1))
                .dateTo(ZonedDateTime.now().plusDays(1))
                .sortBy(NoaSortBy.UPDATE_DATE)
                .sortDirection(Sort.Direction.ASC)
                .page(0)
                .pageSize(10)
                .build();

        // when
        List<Noa> results = noaFilterService.list(filter);

        // then
        assertThat(results).hasSize(3);
    }

    @Test
    public void givenFilter_whenGetCount_thenGetCorrectCount() {
        // given
        NoaCriteriaDTO filter = NoaCriteriaDTO.builder()
                .dateFrom(ZonedDateTime.now().minusDays(1))
                .dateTo(ZonedDateTime.now().plusDays(1))
                .sortBy(NoaSortBy.ETA)
                .sortDirection(Sort.Direction.ASC)
                .page(0)
                .pageSize(10)
                .build();

        // when
        Long count = noaFilterService.getCount(filter);

        // then
        assertThat(count).isEqualTo(3);
    }

    @Test
    public void givenFilter_whenFilterByString_thenFiltered() {
        // given
        NoaCriteriaDTO filter = NoaCriteriaDTO.builder()
                .dateFrom(ZonedDateTime.now().minusDays(1))
                .searchString("different")
                .sortBy(NoaSortBy.IMO)
                .sortDirection(Sort.Direction.DESC)
                .page(0)
                .pageSize(10)
                .build();

        // when
        List<Noa> results = noaFilterService.list(filter);

        // then
        assertThat(results).hasSize(1);
        assertThat(results.getFirst().getShip().getName()).isEqualTo("different name");
    }

    @Test
    public void givenFilter_whenFilterByState_thenFiltered() {
        // given
        NoaCriteriaDTO filter = NoaCriteriaDTO.builder()
                .dateTo(ZonedDateTime.now().plusDays(100))
                .states(List.of(NoaState.PRIVATE))
                .sortBy(NoaSortBy.ETD)
                .sortDirection(Sort.Direction.ASC)
                .searchInCompany(true)
                .build();

        // when
        List<Noa> results = noaFilterService.list(filter);

        // then
        assertThat(results).hasSize(1);
        assertThat(results.getFirst().getShip().getName()).isEqualTo("vessel2");
    }
}
