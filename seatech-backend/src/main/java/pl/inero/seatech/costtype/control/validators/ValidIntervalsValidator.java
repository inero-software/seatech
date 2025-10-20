package pl.inero.seatech.costtype.control.validators;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import pl.inero.seatech.costtype.boundary.controllers.dto.CostTypeIntervalDTO;

import java.util.List;

public class ValidIntervalsValidator implements ConstraintValidator<ValidIntervals, List<CostTypeIntervalDTO>> {
    @Override
    public boolean isValid(List<CostTypeIntervalDTO> intervals, ConstraintValidatorContext constraintValidatorContext) {
        if (intervals == null || intervals.isEmpty()) {
            return true; // No intervals to validate
        }

        // check flipped intervals
        for (CostTypeIntervalDTO interval : intervals) {
            if (interval.getFrom() != null && interval.getTo() != null && interval.getFrom().compareTo(interval.getTo()) > 0) {
                return false;
            }
        }

        // check overlapping intervals
        for (int i = 0; i < intervals.size(); i++) {
            CostTypeIntervalDTO current = intervals.get(i);

            for (int j = i + 1; j < intervals.size(); j++) {
                CostTypeIntervalDTO next = intervals.get(j);

                boolean overlaps = (current.getFrom() == null || next.getTo() == null || current.getFrom().compareTo(next.getTo()) < 0) &&
                                   (next.getFrom() == null || current.getTo() == null || next.getFrom().compareTo(current.getTo()) < 0);

                if (overlaps) {
                    return false;
                }
            }
        }

        return true;
    }
}
