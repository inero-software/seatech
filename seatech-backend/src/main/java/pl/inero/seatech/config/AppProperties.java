package pl.inero.seatech.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@ConfigurationProperties("seatech")
@Getter
@Setter
public class AppProperties {

    /**
     * front-end URL
     */
    public String frontEndUrl = "http://localhost:4200";
    public String frontEndClientId;
    public int welcomeEmailLifespanDays;

    public String keycloakBaseUrl;
    public String keycloakRealm;
    public String keycloakClientUuid;

    public boolean productionDeployment;
    public boolean emailNotificationEnabled;
    public boolean portEmailNotificationEnabled;

    private String portContactEmail;
    private String portTimezoneId;


    /**
     * Used as the directory name for importing data and hosting static map files.
     * - resources/initial-data/{portName}/*
     * - resources/map/{portName}/*
     * Must be lowercase. f. eg. "neverland-port"
     */
    private String portName;
}
