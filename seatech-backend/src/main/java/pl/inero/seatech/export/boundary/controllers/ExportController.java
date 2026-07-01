package pl.inero.seatech.export.boundary.controllers;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.inero.seatech.export.boundary.controllers.dto.NoaBulkExportRequest;
import pl.inero.seatech.export.boundary.services.ExportService;

import java.io.IOException;
import java.io.OutputStream;

@RestController
@RequiredArgsConstructor
@RequestMapping("/export")
public class ExportController {
    private final ExportService exportService;

    @PostMapping("/bulk")
    public void exportNoaData(HttpServletResponse response, @RequestBody NoaBulkExportRequest body) throws IOException {
        Workbook workbook = exportService.generateNoaBulkExport(body.getFilter(), body.getColumns());

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        OutputStream stream = response.getOutputStream();
        workbook.write(stream);
    }
}
