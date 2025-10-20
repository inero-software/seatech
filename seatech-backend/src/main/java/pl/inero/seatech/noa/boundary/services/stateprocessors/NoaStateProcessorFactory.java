package pl.inero.seatech.noa.boundary.services.stateprocessors;

import org.springframework.stereotype.Component;
import pl.inero.seatech.noa.entity.NoaState;

import java.util.Map;

@Component
public class NoaStateProcessorFactory {
    private final Map<NoaState, NoaStateProcessor> stateProcessorMap;

    public NoaStateProcessorFactory(NoaCancel noaCancel, NoaVerify noaVerify, NoaComplete noaComplete, NoaMarkAsDeparted noaMarkAsDeparted) {
        stateProcessorMap = Map.of(
                NoaState.CANCELLED, noaCancel,
                NoaState.VERIFIED, noaVerify,
                NoaState.COMPLETED, noaComplete,
                NoaState.NOTICED_ABT_DEPARTURE, noaMarkAsDeparted
        );
    }

    public NoaStateProcessor getProcessor(NoaState state) {
        return stateProcessorMap.get(state);
    }
}
