package pl.inero.seatech.costtype.boundary.mappers;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import pl.inero.seatech.TestsConfig;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.costtype.boundary.controllers.dto.CostTypeDTO;
import pl.inero.seatech.costtype.boundary.controllers.dto.PlannedPriceUpdateDTO;
import pl.inero.seatech.costtype.entity.*;
import pl.inero.seatech.quay.control.repositories.QuayRepository;
import pl.inero.seatech.quay.entity.Quay;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static pl.inero.seatech.account.boundary.services.AccountService.LOCALE_FALLBACK;

@SpringBootTest
@Import(TestsConfig.class)
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
public class CostTypeMapperTest {
    @Autowired
    private CostTypeMapper costTypeMapper;

    @Autowired
    private QuayRepository quayRepository;

    @Autowired
    private AppProperties appProperties;

    @Test
    public void givenPlannedPriceUpdateDTO_whenMapToPlannedPriceUpdate_thenReturnCorrectPlannedPriceUpdate() {
        // given
        CostType costType = new CostType();
        PlannedPriceUpdateDTO ppuDTO = PlannedPriceUpdateDTO.builder()
                .date(ZonedDateTime.now().plusDays(7))
                .price(BigDecimal.TEN)
                .build();

        // when
        PlannedPriceUpdate ppu = costTypeMapper.mapToPlannedPriceUpdate(ppuDTO, costType);

        // then
        assertThat(ppu.getDate()).isEqualTo(DateUtils.zonedToLocal(ppuDTO.getDate(), appProperties.getPortTimezoneId()));
        assertThat(ppu.getPrice()).isEqualTo(ppuDTO.getPrice());
        assertThat(ppu.getCostType()).isEqualTo(costType);
    }

    @Test
    public void givenCostType_whenMapToDTO_thenReturnCorrectDTO() {
        // given
        List<Quay> quays = quayRepository.findAllByIdIn(List.of(2, 4));
        List<String> quayBids = quays.stream()
                .map(Quay::getBid)
                .map(UUID::toString)
                .toList();

        PlannedPriceUpdate ppu = new PlannedPriceUpdate(
                LocalDateTime.now().plusDays(7),
                BigDecimal.TEN,
                null
        );

        CostType costType = new CostType(
                BigDecimal.ONE,
                "DKK",
                List.of(new Unit("hour", 1, new BigDecimal("0.5")), new Unit("ton", 1, new BigDecimal("0.5"))),
                CostCategory.SERVICE,
                CostTypeTag.SINGLE_CALL,
                quays
        );

        costType.setPlannedPriceUpdate(ppu);
        ppu.setCostType(costType);

        // when
        CostTypeDTO costTypeDTO = costTypeMapper.mapToDTO(costType, new CostTypeMapper.CostTypeMappingContext(LOCALE_FALLBACK));
        PlannedPriceUpdateDTO ppuDTO = costTypeDTO.getPlannedPriceUpdate();
        
        // then
        assertThat(costTypeDTO.getBid()).isEqualTo(costType.getBid());
        assertThat(costTypeDTO.getPrice()).isEqualTo(costType.getPrice());
        assertThat(costTypeDTO.getCurrency()).isEqualTo(costType.getCurrency());
        assertThat(costTypeDTO.getUnit()).isEqualTo("DKK/hour/ton");
        assertThat(costTypeDTO.getQuayBids()).containsExactlyInAnyOrderElementsOf(quayBids);
        assertThat(costTypeDTO.getType()).isEqualTo(costType.getCategory());

        assertThat(DateUtils.zonedToLocal(ppuDTO.getDate(), appProperties.getPortTimezoneId())).isEqualTo(ppu.getDate());
        assertThat(ppuDTO.getPrice()).isEqualTo(ppu.getPrice());
    }
}
