package pl.inero.seatech.costtype.boundary.services;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import pl.inero.seatech.TestsConfig;
import pl.inero.seatech.costtype.boundary.controllers.dto.CostTypeDTO;
import pl.inero.seatech.costtype.boundary.controllers.dto.CostTypeEditDTO;
import pl.inero.seatech.costtype.boundary.controllers.dto.PlannedPriceUpdateDTO;
import pl.inero.seatech.costtype.boundary.exceptions.CostTypeException;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.quay.control.repositories.QuayRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static pl.inero.seatech.account.boundary.services.AccountService.LOCALE_FALLBACK;

@SpringBootTest
@Import(TestsConfig.class)
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
public class CostTypeServiceTest {
    // refer to src/main/resources/pl/inero/seatech/config/initial_cost_types.csv

    @Autowired
    private CostTypeService costTypeService;
    
    @Autowired
    private QuayRepository quayRepository;

    @Test
    @Transactional
    public void givenNoType_whenGetCostTypes_thenReturnAllCostTypes() {
        // given
        CostCategory type = null;

        // when
        List<CostTypeDTO> costTypes = costTypeService.getCostTypes(type, LOCALE_FALLBACK);

        // then
        assertThat(costTypes).hasSize(38);
    }

    @Test
    @Transactional
    public void givenType_whenGetCostTypes_thenReturnFilteredCostTypes() {
        // given
        CostCategory type = CostCategory.SERVICE;

        // when
        List<CostTypeDTO> costTypes = costTypeService.getCostTypes(type, LOCALE_FALLBACK);

        // then
        assertThat(costTypes).hasSize(26);
    }

    @Test
    @Transactional
    public void givenDuplicateUpdates_whenUpdateCostTypes_thenThrowException() {
        // given
        CostTypeDTO commodityDue = costTypeService.getCostTypes(CostCategory.COMMODITY_DUE, LOCALE_FALLBACK).getFirst();

        CostTypeEditDTO commodityDueEdit = CostTypeEditDTO.builder()
                .bid(commodityDue.getBid())
                .priceUpdate(
                    PlannedPriceUpdateDTO.builder()
                        .date(ZonedDateTime.now().plusDays(7))
                        .price(new BigDecimal("10.0"))
                        .build()
                )
                .build();

        // when
        Throwable thrown = catchThrowable(() -> costTypeService.updateCostTypes(List.of(commodityDueEdit, commodityDueEdit)));

        // then
        assertThat(thrown).isInstanceOf(CostTypeException.class);
    }

    @Test
    @Transactional
    public void givenEditOfInvalidCostTypes_whenUpdateCostTypes_thenThrowException() {
        // given
        CostTypeEditDTO invalidEdit = CostTypeEditDTO.builder()
                .bid(UUID.randomUUID())
                .priceUpdate(
                        PlannedPriceUpdateDTO.builder()
                                .date(ZonedDateTime.now().plusDays(7))
                                .price(new BigDecimal("10.0"))
                                .build()
                )
                .build();

        // when
        Throwable thrown = catchThrowable(() -> costTypeService.updateCostTypes(List.of(invalidEdit)));

        // then
        assertThat(thrown).isInstanceOf(CostTypeException.class);
    }

    @Test
    @Transactional
    public void givenEdits_whenUpdateCostTypes_thenUpdateCostTypes() {
        ZonedDateTime now = ZonedDateTime.now().withNano(0);
        // given
        CostTypeDTO commodityDue = costTypeService.getCostTypes(CostCategory.COMMODITY_DUE, LOCALE_FALLBACK).getFirst();
        CostTypeDTO service = costTypeService.getCostTypes(CostCategory.SERVICE, LOCALE_FALLBACK).getFirst();
        CostTypeDTO shippingDue = costTypeService.getCostTypes(CostCategory.SHIPPING_DUE, LOCALE_FALLBACK).getFirst();

        String quayOneBid = quayRepository.findById(1).orElseThrow().getBid().toString();

        CostTypeEditDTO commodityDueEdit = CostTypeEditDTO.builder()
                .bid(commodityDue.getBid()) // update only quays
                .quayBids(List.of(quayOneBid))
                .build();

        CostTypeEditDTO serviceEdit = CostTypeEditDTO.builder()
                .bid(service.getBid()) // update both quays and price
                .quayBids(List.of(quayOneBid))
                .priceUpdate(PlannedPriceUpdateDTO.builder()
                        .date(now.plusDays(7))
                        .price(new BigDecimal("10.0"))
                        .build())
                .build();

        CostTypeEditDTO shippingDueEdit = CostTypeEditDTO.builder()
                .bid(shippingDue.getBid()) // update only price
                .priceUpdate(PlannedPriceUpdateDTO.builder()
                        .date(now.plusDays(7))
                        .price(new BigDecimal("10.0"))
                        .build())
                .build();

        // when
        costTypeService.updateCostTypes(List.of(commodityDueEdit, serviceEdit, shippingDueEdit));

        // then
        CostTypeDTO updatedCommodityDue = costTypeService.getCostType(commodityDue.getBid(), LOCALE_FALLBACK);
        CostTypeDTO updatedService = costTypeService.getCostType(service.getBid(), LOCALE_FALLBACK);
        CostTypeDTO updatedShippingDue = costTypeService.getCostType(shippingDue.getBid(), LOCALE_FALLBACK);

        assertThat(updatedCommodityDue.getQuayBids()).isEqualTo(commodityDueEdit.getQuayBids());
        assertThat(updatedCommodityDue.getPrice()).isEqualTo(commodityDue.getPrice());

        assertThat(updatedService.getQuayBids()).isEqualTo(serviceEdit.getQuayBids());
        assertThat(updatedService.getPrice()).isEqualTo(service.getPrice());
        assertThat(updatedService.getPlannedPriceUpdate()).isNotNull();
        assertThat(updatedService.getPlannedPriceUpdate().getPrice()).isEqualTo(serviceEdit.getPriceUpdate().getPrice());
        assertThat(updatedService.getPlannedPriceUpdate().getDate()).isEqualTo(serviceEdit.getPriceUpdate().getDate());

        assertThat(updatedShippingDue.getQuayBids()).isEqualTo(shippingDue.getQuayBids());
        assertThat(updatedShippingDue.getPrice()).isEqualTo(shippingDue.getPrice());
        assertThat(updatedShippingDue.getPlannedPriceUpdate()).isNotNull();
        assertThat(updatedShippingDue.getPlannedPriceUpdate().getPrice()).isEqualTo(shippingDueEdit.getPriceUpdate().getPrice());
        assertThat(updatedShippingDue.getPlannedPriceUpdate().getDate()).isEqualTo(shippingDueEdit.getPriceUpdate().getDate());
    }
}
