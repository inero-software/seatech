package pl.inero.seatech.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;
import pl.inero.seatech.export.boundary.controllers.dto.ExportColumn;

@ConfigurationProperties("seatech.features")
@Getter
@Setter
public class FeaturesConfig {

    @NestedConfigurationProperty
    private EtdConfig etd;

    private boolean calculateDaysByHours;
    
    private boolean lastPortOptional;
    private boolean nextPortOptional;

    private String defaultCargoOperations;
    private String defaultCallPurpose;

    private boolean sendMapScreenshotInEmailAfterConfirm;

    @NestedConfigurationProperty
    private DocumentsConfig documents;

    private ExportColumn[] defaultOmitExportColumns;
}
