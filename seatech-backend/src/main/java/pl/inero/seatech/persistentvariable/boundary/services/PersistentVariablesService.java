package pl.inero.seatech.persistentvariable.boundary.services;

import lombok.extern.java.Log;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.stereotype.Service;
import pl.inero.seatech.persistentvariable.boundary.services.formatters.LocalDateTimeFormatter;
import pl.inero.seatech.persistentvariable.control.repositories.PersistentVariableRepository;
import pl.inero.seatech.persistentvariable.entity.PersistentVariable;

@Service
@Log
public class PersistentVariablesService {
    private final PersistentVariableRepository persistentVariableRepository;
    private final DefaultFormattingConversionService conversionService;

    public PersistentVariablesService(PersistentVariableRepository persistentVariableRepository) {
        this.persistentVariableRepository = persistentVariableRepository;

        conversionService = new DefaultFormattingConversionService(false);
        conversionService.addFormatter(new LocalDateTimeFormatter());
    }

    public<T> void save(String name, T value) {
        PersistentVariable pv = persistentVariableRepository.findByName(name);
        if (pv == null) {
            pv = new PersistentVariable();
            pv.setName(name);
        }
        try {
            pv.setValue(conversionService.convert(value, String.class));
            persistentVariableRepository.save(pv);
        } catch (Exception e) {
            log.severe("Couldn't serialize persistent variable. Not saving.  Name: " + name + ". Value: " + value + ". Exception Message: " + e.getMessage());
        }
    }

    public<T> T get(String name, Class<T> targetType) {
        PersistentVariable pv = persistentVariableRepository.findByName(name);
        if (pv == null) {
            return null;
        }

        try {
            return conversionService.convert(pv.getValue(), targetType);
        } catch (Exception e) {
            log.severe("Couldn't deserialize persistent variable. Returning null instead.  Name: " + name + ". Value: " + pv.getValue() + ". Converting to type: " + targetType.getName() + ". Exception Message: " + e.getMessage());
            return null;
        }
    }

    public<T> T getOrDefault(String name, Class<T> targetType, T defaultValue) {
        T value = get(name, targetType);
        return value != null ? value : defaultValue;
    }
}
