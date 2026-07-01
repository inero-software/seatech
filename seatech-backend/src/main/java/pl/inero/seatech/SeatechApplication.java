package pl.inero.seatech;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.config.FeaturesConfig;

@SpringBootApplication
@EnableTransactionManagement
@EnableConfigurationProperties({AppProperties.class, FeaturesConfig.class})
public class SeatechApplication {

	public static void main(String[] args) {
		SpringApplication.run(SeatechApplication.class, args);
	}
}

