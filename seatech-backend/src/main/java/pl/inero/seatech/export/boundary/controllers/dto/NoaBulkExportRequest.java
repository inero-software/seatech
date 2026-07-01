package pl.inero.seatech.export.boundary.controllers.dto;

import lombok.Data;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaCriteriaDTO;

import java.util.List;

@Data
public class NoaBulkExportRequest {
    private NoaCriteriaDTO filter;
    private List<ExportColumn> columns; 
}
