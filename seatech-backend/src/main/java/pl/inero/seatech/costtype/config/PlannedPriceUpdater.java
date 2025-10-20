package pl.inero.seatech.costtype.config;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import pl.inero.seatech.costtype.boundary.controllers.dto.CostTypeIntervalDTO;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.control.repositories.PlannedPriceUpdateRepository;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.CostTypeInterval;
import pl.inero.seatech.costtype.entity.PlannedPriceUpdate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
@Log
public class PlannedPriceUpdater {
    private final PlannedPriceUpdateRepository plannedPriceUpdateRepository;
    private final CostTypeRepository costTypeRepository;

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${seatech.price-updates-cron}")
    @Transactional
    void applyPlannedPrices() {
        LocalDateTime now = LocalDateTime.now();
        log.info("Applying planned prices at " + now);

        List<PlannedPriceUpdate> updates = plannedPriceUpdateRepository.findAllByDateBefore(now.plusMinutes(1));
        updates.forEach(this::applyPlannedPrice);

        log.info("Applied " + updates.size() + " planned prices.");
    }

    private void applyPlannedPrice(PlannedPriceUpdate update) {
        CostType costType = update.getCostType();

        applyChanges(costType, update.getPrice(), update.getIntervals() == null ? null : update.getIntervals().stream()
                .map(interval -> CostTypeIntervalDTO.builder()
                        .from(interval.getFromValue())
                        .to(interval.getToValue())
                        .price(interval.getPrice())
                        .build())
                .toList());

        plannedPriceUpdateRepository.delete(update);
        costType.setPlannedPriceUpdate(null);
        costTypeRepository.save(costType);
    }

    public void applyChanges(CostType costType, BigDecimal price, List<CostTypeIntervalDTO> intervals) {
        if (price != null) {
            costType.setPrice(price);
        }

        if (intervals != null) {
            if (costType.getIntervals() != null) {
                costType.getIntervals().clear();
            } else {
                costType.setIntervals(new ArrayList<>());
            }

            costType.getIntervals().addAll(
                    intervals.stream().map(
                            interval -> new CostTypeInterval(interval.getFrom(), interval.getTo(), interval.getPrice(), costType)
                    ).toList()
            );
        }
    }
}
