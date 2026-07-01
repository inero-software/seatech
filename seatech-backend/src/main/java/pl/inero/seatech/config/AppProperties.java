package pl.inero.seatech.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Locale;

@ConfigurationProperties("seatech")
@Getter
@Setter
public class AppProperties {

    public static Locale DEFAULT_LOCALE = Locale.US;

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
    public boolean ignorePersonalEmailsToPortStaff;

    private String portContactEmail;
    private String portTimezoneId;

    private String bucketAccessKey;
    private String bucketSecretKey;
    private String bucketEndpoint;
    private String bucketRegion;
    private String bucketName;

    /**
     * Used as the directory name for importing data and hosting static map files.
     * - resources/initial-data/{portName}/*
     * - resources/map/{portName}/*
     * Must be lowercase and cannot contain special characters. f. eg. "neverland-port"
     */
    private String portName;
}
