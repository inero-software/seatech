package pl.inero.seatech.vesselfinderapi.boundary.services;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import pl.inero.seatech.TestsConfig;
import pl.inero.seatech.vesselfinderapi.boundary.dto.VesselDetailsDTO;
import pl.inero.seatech.vesselfinderapi.config.VesselfinderApiConfig;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestsConfig.class)
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
public class ImoDetailsCachingServiceTest {
    @Autowired
    private ImoDetailsCachingService imoDetailsCachingService;

    @Autowired
    private VesselfinderApiConfig vesselfinderApiConfig;

    private static final String TEST_IMO_NUMBER = "1234567";

    @BeforeEach
    public void setUp() {
        imoDetailsCachingService.deleteAllCachedItems();
    }

    @Test
    public void givenNoCache_whenGetDetails_thenReturnNull() {
        // when
        VesselDetailsDTO result = imoDetailsCachingService.getVesselDetails(TEST_IMO_NUMBER);

        // then
        assertThat(result).isNull();
    }

    @Test
    public void givenCache_whenGetDetails_thenReturnDetails() {
        // given
        VesselDetailsDTO vesselDetailsDTO = VesselDetailsDTO.builder().build();
        imoDetailsCachingService.cacheVesselDetails(TEST_IMO_NUMBER, vesselDetailsDTO);

        // when
        VesselDetailsDTO result = imoDetailsCachingService.getVesselDetails(TEST_IMO_NUMBER);

        // then
        assertThat(result).isEqualTo(vesselDetailsDTO);
    }

    @Test
    public void givenFullCache_whenCacheDetails_thenIgnore() {
        // given
        for (int i = 0; i < vesselfinderApiConfig.getCacheMaxSize(); i++) {
            imoDetailsCachingService.cacheVesselDetails(String.valueOf(i), VesselDetailsDTO.builder().build());
        }

        // when
        imoDetailsCachingService.cacheVesselDetails(TEST_IMO_NUMBER, VesselDetailsDTO.builder().build());

        // then
        assertThat(imoDetailsCachingService.getVesselDetails(TEST_IMO_NUMBER)).isNull();
    }

    @Test
    public void givenFreshCache_whenClearCache_thenNothingChanges() {
        // given
        VesselDetailsDTO vesselDetailsDTO = VesselDetailsDTO.builder().build();
        imoDetailsCachingService.cacheVesselDetails(TEST_IMO_NUMBER, vesselDetailsDTO);

        // when
        imoDetailsCachingService.clearCache();

        // then
        assertThat(imoDetailsCachingService.getCachedItemsCount()).isEqualTo(1);
    }
}
