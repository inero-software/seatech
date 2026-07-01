package pl.inero.seatech.vesselfinderapi.boundary.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MasterDTO {
    @JsonProperty("IMO")
    private Long imo;

    @JsonProperty("NAME")
    private String name;

    @JsonProperty("FLAG")
    private String flag;

    @JsonProperty("OWNER")
    private String owner;

    @JsonProperty("MAXDRAUGHT")
    private BigDecimal maxDraft;

    @JsonProperty("GT")
    private Integer grossTonnage;

    @JsonProperty("NT")
    private Integer netTonnage;

    @JsonProperty("DWT")
    private Integer deadweight;

    @JsonProperty("LENGTH")
    private BigDecimal length;

    @JsonProperty("TYPE")
    private String type;
}
