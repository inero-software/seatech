package pl.inero.seatech.vesselfinderapi.boundary.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pl.inero.seatech.vesselfinderapi.boundary.dto.VesselDetailsDTO;
import pl.inero.seatech.vesselfinderapi.config.VesselfinderApiConfig;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Log
@RequiredArgsConstructor
@EnableScheduling
@Service
public class ImoDetailsCachingService {
    private record CacheItem(VesselDetailsDTO vesselDetailsDTO, long timestamp) {}

    private static final ConcurrentHashMap<String, CacheItem> cache = new ConcurrentHashMap<>();
    private final VesselfinderApiConfig config;

    public VesselDetailsDTO getVesselDetails(String imo) {
        CacheItem item = cache.get(imo);
        if (item == null) {
            return null;
        }
        if (System.currentTimeMillis() - item.timestamp() > config.getCacheValidity()) {
            cache.remove(imo);
            return null;
        }
        log.info("Cache hit for " + imo);
        return item.vesselDetailsDTO();
    }

    public void cacheVesselDetails(String imo, VesselDetailsDTO vesselDetailsDTO) {
        if(cache.size() >= config.getCacheMaxSize()) {
            log.warning("Cache is full, ignoring caching " + imo);
            return;
        }
        cache.put(imo, new CacheItem(vesselDetailsDTO, System.currentTimeMillis()));
    }

    public int getCachedItemsCount() {
        return cache.size();
    }

    public void deleteAllCachedItems() {
        cache.clear();
    }

    @Scheduled(fixedDelayString = "${vesselfinder.cache.validity}", initialDelayString = "${vesselfinder.cache.validity}")
    public void clearCache() {
        long now = System.currentTimeMillis();
        List<String> imosToRemove = cache.entrySet().stream()
                .filter(entry -> now - entry.getValue().timestamp() > config.getCacheValidity())
                .map(Map.Entry::getKey)
                .toList();

        cache.keySet().removeAll(imosToRemove);

        log.info("Cleared " + imosToRemove.size() + " items from cache. New cache size: " + cache.size());
    }
}
