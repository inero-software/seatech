package pl.inero.seatech.costtype.config;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Limit;
import pl.inero.seatech.TestsConfig;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.control.repositories.PlannedPriceUpdateRepository;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.PlannedPriceUpdate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestsConfig.class)
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
public class PlannedPriceUpdaterTest {
    @Autowired
    private CostTypeRepository costTypeRepository;

    @Autowired
    private PlannedPriceUpdater plannedPriceUpdater;

    private PlannedPriceUpdate planPriceIncreaseInDays(CostType costType, int days) {
        PlannedPriceUpdate ppu = new PlannedPriceUpdate(
                LocalDateTime.now().plusDays(days),
                costType.getPrice().add(new BigDecimal("100")),
                costType
        );

        costType.setPlannedPriceUpdate(ppu);
        return ppu;
    }

    @Test
    public void givenPlannedPriceUpdates_whenApplyingPlannedPrices_thenPricesAreUpdated() {
        // given
        List<CostType> costTypes = costTypeRepository.findAllBy(Limit.of(2));

        CostType costTypeToPlan = costTypes.get(0);
        CostType costTypeToPlanAndUpdate = costTypes.get(1);

        PlannedPriceUpdate futurePriceUpdate = planPriceIncreaseInDays(costTypeToPlan, 1);
        PlannedPriceUpdate pastPriceUpdate = planPriceIncreaseInDays(costTypeToPlanAndUpdate, -1);

        costTypeRepository.save(costTypeToPlan);
        costTypeRepository.save(costTypeToPlanAndUpdate);

        // when
        plannedPriceUpdater.applyPlannedPrices();

        // then
        CostType updatedCostTypeToPlan = costTypeRepository.findByBid(costTypeToPlan.getBid());
        CostType updatedCostTypeToPlanAndUpdate = costTypeRepository.findByBid(costTypeToPlanAndUpdate.getBid());

        assertThat(updatedCostTypeToPlan.getPrice()).isEqualTo(costTypeToPlan.getPrice());
        assertThat(updatedCostTypeToPlan.getPlannedPriceUpdate()).isNotNull();
        assertThat(updatedCostTypeToPlan.getPlannedPriceUpdate().getDate()).isAfter(LocalDateTime.now());
        assertThat(updatedCostTypeToPlan.getPlannedPriceUpdate().getPrice()).isEqualTo(futurePriceUpdate.getPrice());

        assertThat(updatedCostTypeToPlanAndUpdate.getPrice()).isEqualTo(pastPriceUpdate.getPrice());
        assertThat(updatedCostTypeToPlanAndUpdate.getPlannedPriceUpdate()).isNull();
    }

    @AfterAll
    public static void cleanup(@Autowired PlannedPriceUpdateRepository plannedPriceUpdateRepository) {
        plannedPriceUpdateRepository.deleteAll();
    }
}
