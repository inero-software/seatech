package pl.inero.seatech.constants.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ServerFeatures {
    private DefaultEtdSettings defaultEtd;
    private DocumentUploadSettings documentUpload;
    private boolean calculateDaysByHours;
    private String defaultCallPurpose;
    private String defaultCargoOperations;
    private boolean lastPortOptional;
    private boolean nextPortOptional;
    private boolean sendMapScreenshotInEmailAfterConfirm;
    private List<String> defaultExportColumns;
}
