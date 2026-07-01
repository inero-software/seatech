package pl.inero.seatech.constants.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import pl.inero.seatech.auth.entity.Roles;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.config.FeaturesConfig;
import pl.inero.seatech.constants.boundary.controllers.dto.*;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.costtype.entity.CostTypeTag;
import pl.inero.seatech.export.boundary.controllers.dto.ExportColumn;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaSortBy;
import pl.inero.seatech.noa.control.repositories.CargoOperationsRepository;
import pl.inero.seatech.noa.control.repositories.ShipTypeRepository;
import pl.inero.seatech.noa.entity.CargoOperations;
import pl.inero.seatech.noa.entity.NoaState;
import pl.inero.seatech.noa.entity.ShipType;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ConstantsService {
    private final AppProperties appProperties;
    private final CargoOperationsRepository cargoOperationsRepository;
    private final ShipTypeRepository shipTypeRepository;
    private final FeaturesConfig featuresConfig;

    public EnumDTO getEnums() {
        return EnumDTO.builder()
                .costCategory(enumNames(CostCategory.class))
                .costTypeTag(enumNames(CostTypeTag.class))
                .noaSortBy(enumNames(NoaSortBy.class))
                .sortDirection(enumNames(Sort.Direction.class))
                .cargoOperations(getCargoOperations())
                .shipType(getShipTypes())
                .noaState(enumNames(NoaState.class))
                .role(rolesList())
                .exportColumn(enumNames(ExportColumn.class))
                .build();
    }

    private List<String> getCargoOperations() {
        return cargoOperationsRepository.findAllByOrderByPriorityAsc().stream()
                .map(CargoOperations::getValue)
                .toList();
    }

    private List<String> getShipTypes() {
        return shipTypeRepository.findAllByOrderByPriorityAsc().stream()
                .map(ShipType::getValue)
                .toList();
    }

    private List<String> enumNames(Class<? extends Enum<?>> enumClass) {
        return Arrays.stream(enumClass.getEnumConstants())
                .map(Enum::name)
                .toList();
    }

    private List<String> rolesList() {
        return List.of(
                Roles.ADMIN,
                Roles.PORT_CONTROLLER,
                Roles.PORT_COORDINATOR,
                Roles.SHIP_ADMIN,
                Roles.SHIPPING_AGENT,
                Roles.VIEWER
        );
    }

    private DefaultEtdSettings getDefaultEtdSettings() {
        return !featuresConfig.getEtd().isDefaultEtd()
                ? null
                : DefaultEtdSettings.builder()
                        .plusDays(featuresConfig.getEtd().getDefaultEtdPlusDays())
                        .timeRelative(featuresConfig.getEtd().isDefaultEtdTimeRelative())
                        .hour(featuresConfig.getEtd().getDefaultEtdHour())
                        .minute(featuresConfig.getEtd().getDefaultEtdMinute())
                        .build();
    }

    private DocumentUploadSettings getDocumentUploadSettings() {
        return !featuresConfig.getDocuments().isEnableDocumentUpload()
                ? null
                : DocumentUploadSettings.builder()
                        .maxDocumentSizeMb((int) featuresConfig.getDocuments().getMaxDocumentSize().toMegabytes())
                        .maxTotalDocumentsSizeMb((int) featuresConfig.getDocuments().getMaxTotalDocumentsSize().toMegabytes())
                        .allowedDocumentExtensions(Arrays.asList(featuresConfig.getDocuments().getAllowedDocumentExtensions()))
                        .build();
    }

    public ServerConfig getServerConfig() {
        Set<ExportColumn> defaultOmitExportColumns = Set.of(featuresConfig.getDefaultOmitExportColumns());
        List<String> defaultExportColumns = Arrays.stream(ExportColumn.class.getEnumConstants())
                .filter(column -> !defaultOmitExportColumns.contains(column))
                .map(Enum::name)
                .toList();

        return ServerConfig.builder()
                .portContactEmail(appProperties.getPortContactEmail())
                .features(ServerFeatures.builder()
                        .defaultEtd(getDefaultEtdSettings())
                        .documentUpload(getDocumentUploadSettings())
                        .calculateDaysByHours(featuresConfig.isCalculateDaysByHours())
                        .defaultCallPurpose(featuresConfig.getDefaultCallPurpose())
                        .defaultCargoOperations(featuresConfig.getDefaultCargoOperations())
                        .nextPortOptional(featuresConfig.isNextPortOptional())
                        .lastPortOptional(featuresConfig.isLastPortOptional())
                        .sendMapScreenshotInEmailAfterConfirm(featuresConfig.isSendMapScreenshotInEmailAfterConfirm())
                        .defaultExportColumns(defaultExportColumns)
                        .build())
                .build();
    }
}
