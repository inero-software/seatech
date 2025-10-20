package pl.inero.seatech.admin.boundary.controllers.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class GenerateNoasDTO {
    @Min(0)
    @Max(400)
    int count;

    @DateTimeFormat(pattern = "dd/MM/yyyy HH:mm")
    LocalDateTime dateFrom;

    @DateTimeFormat(pattern = "dd/MM/yyyy HH:mm")
    LocalDateTime dateTo;
}
