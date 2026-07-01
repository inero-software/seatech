package pl.inero.seatech.config;

import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.springframework.stereotype.Service;
import pl.inero.seatech.commons.utils.CsvParsingUtils;
import pl.inero.seatech.company.control.repositories.CompanyRepository;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.costtype.entity.*;
import pl.inero.seatech.costtype.control.repositories.UnitRepository;
import pl.inero.seatech.noa.control.repositories.CargoOperationsRepository;
import pl.inero.seatech.noa.control.repositories.ShipTypeRepository;
import pl.inero.seatech.noa.entity.CargoOperations;
import pl.inero.seatech.noa.entity.ShipType;
import pl.inero.seatech.quay.control.repositories.QuayRepository;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.quay.entity.Quay;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.*;
import java.nio.file.Paths;
import java.util.stream.IntStream;

@Log
@Service
@RequiredArgsConstructor
public class InitialFixture {

    private final QuayRepository quayRepository;
    private final CostTypeRepository costTypeRepository;
    private final UnitRepository unitRepository;
    private final CompanyRepository companyRepository;
    private final AppProperties appProperties;

    private static final String INITIAL_DATA_DIR = "initial-data";
    private static final String QUAYS_FILENAME = "quays.csv";
    private static final String COST_TYPES_FILENAME = "cost_types.csv";
    private static final String SHIP_TYPES_FILENAME = "ship_types.csv";
    private static final String CARGO_OPERATIONS_FILENAME = "cargo_operations.csv";
    private static final String TEST_COMPANIES_PATH = "test-data/companies.csv";
    private final CargoOperationsRepository cargoOperationsRepository;
    private final ShipTypeRepository shipTypeRepository;

    @PostConstruct
    @Transactional
    public void init() throws IOException {
        if (quayRepository.count() > 0) {
            log.info("Initial data already exists, skipping fixture");
            return;
        }

        if (!appProperties.productionDeployment) {
            List<Company> companies = loadCompanies();
            companyRepository.saveAll(companies);
        }

        // In the earlier versions, ShipType and CargoOperations were enums. The migration V32 sets up the dictionary
        // tables with values from the enums, so that the existing instances remain unaffected. If we are setting up
        // a new instance, delete the entries created by the migration and insert data from CSVs.
        List<ShipType> shipTypes = loadShipTypes();
        shipTypeRepository.deleteAll();
        shipTypeRepository.saveAll(shipTypes);

        cargoOperationsRepository.deleteAll();
        List<CargoOperations> cargoOperations = loadCargoOperations();
        cargoOperationsRepository.saveAll(cargoOperations);

        List<Quay> quays = loadQuays();
        quayRepository.saveAll(quays);

        Map<String, Integer> unitIndices = new HashMap<>();
        List<Unit> units = loadUnits(unitIndices);

        if (units.isEmpty()) {
            return;
        }

        unitRepository.saveAll(units);

        List<CostType> costTypes = loadCostTypes(unitIndices, units, quays);
        costTypeRepository.saveAll(costTypes);
    }

    private List<Company> loadCompanies() throws IOException {
        return CsvParsingUtils.loadCsv(TEST_COMPANIES_PATH, 1,
                // parts = [name]
                parts -> new Company(parts[0])
        );
    }

    private List<ShipType> loadShipTypes() throws IOException {
        return CsvParsingUtils.loadCsv(getInitialDataPath(SHIP_TYPES_FILENAME), 2,
                // parts = [value, priority]
                parts -> new ShipType(parts[0], Integer.parseInt(parts[1]))
        );
    }

    private List<CargoOperations> loadCargoOperations() throws IOException {
        return CsvParsingUtils.loadCsv(getInitialDataPath(CARGO_OPERATIONS_FILENAME), 2,
                // parts = [value, priority]
                parts -> new CargoOperations(parts[0], Integer.parseInt(parts[1]))
        );
    }

    private List<Quay> loadQuays() throws IOException {
        return CsvParsingUtils.loadCsv(getInitialDataPath(QUAYS_FILENAME), 5,
                // parts = [id, start, end, depth, name]
                parts -> new Quay(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), new BigDecimal(parts[3]), parts[4])
        );
    }

    private List<Unit> loadUnits(Map<String, Integer> unitIndices) throws IOException {
        try {
            return CsvParsingUtils.loadCsvFlat(getInitialDataPath(COST_TYPES_FILENAME), 10,
                    parts -> {
                        // parts = [name, description, price, currency, units list, category, tag, quays list, step_size, decimal_places]
                        List<String> unitNames = Arrays.stream(parts[4].split(","))
                                .map(String::trim)
                                .filter(s -> !s.isEmpty())
                                .toList();

                        List<String> stepSizes = Arrays.stream(parts[8].split(","))
                                .map(String::trim)
                                .toList();

                        List<String> decimalPlacesList = Arrays.stream(parts[9].split(","))
                                .map(String::trim)
                                .toList();

                        return IntStream.range(0, unitNames.size())
                                .filter(i -> {
                                    String name = unitNames.get(i);
                                    if (!unitIndices.containsKey(name)) {
                                        unitIndices.put(name, unitIndices.size());
                                        return true;
                                    }
                                    return false;
                                })
                                .mapToObj(i -> {
                                    String name = unitNames.get(i);
                                    BigDecimal stepSize = (i < stepSizes.size() && !stepSizes.get(i).isEmpty()) ? new BigDecimal(stepSizes.get(i)) : null;
                                    Integer decimalPlaces = (i < decimalPlacesList.size() && !decimalPlacesList.get(i).isEmpty()) ? Integer.valueOf(decimalPlacesList.get(i)) : null;
                                    return new Unit(name, decimalPlaces, stepSize);
                                });
                    });
        } catch (Exception exception) {
            log.warning("Error loading units from CSV: " + exception.getMessage());
            return Collections.emptyList();
        }
    }

    private List<CostType> loadCostTypes(Map<String, Integer> unitIndices, List<Unit> units, List<Quay> quays) throws IOException {
        return CsvParsingUtils.loadCsv(getInitialDataPath(COST_TYPES_FILENAME), 10,
                parts -> {
                    // parts = [name, description, price, currency, units list, category, tag, quays list, step_size, decimal_places]
                    CostTypeTag tag = parts[6].isEmpty() ? null : CostTypeTag.valueOf(parts[6]);
                    List<Unit> costUnits = Arrays.stream(parts[4].split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(unitIndices::get).map(units::get).toList();
                    List<Quay> costQuays = Arrays.stream(parts[7].split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(Integer::parseInt).map(i -> quays.get(i - 1)).toList();

                    CostType costType = new CostType(new BigDecimal(parts[2]), parts[3], costUnits, CostCategory.valueOf(parts[5]), tag, costQuays);
                    List<Translation> translations = List.of(
                            new Translation(0, parts[0], parts[1], "en", costType),
                            new Translation(0, "[pl]" + parts[0], "[pl]" + parts[1], "pl", costType),
                            new Translation(0, "[da]" + parts[0], "[da]" + parts[1], "da", costType)
                    );
                    costType.setTranslations(translations);

                    if (CostTypeTag.VARIABLE_ELECTRICITY.equals(tag)) {
                        costType.setMonth(YearMonth.now().atDay(1));
                    }

                    return costType;
                }
        );
    }

    private String getInitialDataPath(String filename) {
        return String.valueOf(Paths.get(INITIAL_DATA_DIR, appProperties.getPortName(), filename));
    }
}
