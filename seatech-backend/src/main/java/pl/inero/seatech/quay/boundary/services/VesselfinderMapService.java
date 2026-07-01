package pl.inero.seatech.quay.boundary.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.jetbrains.annotations.NotNull;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Map;

@Log
@Service
@RequiredArgsConstructor
public class VesselfinderMapService {

    public static final int HORIZONTAL_GUI_OFFSET = 50;
    @Value("${seatech.port-name}")
    private String portName;

    private final ResourceLoader resourceLoader;

    private String defaultLatitude;
    private String defaultLongitude;
    private String defaultZoom;
    private int defaultWidth;
    private int defaultHeight;
    private boolean defaultShowNames;

    @PostConstruct
    public void loadMapConfig() {
        try {
            String resourcePath = "classpath:map/" + portName + "/map-config.json";
            Resource resource = resourceLoader.getResource(resourcePath);

            if (!resource.exists()) {
                log.warning("Map config file not found at " + resourcePath + ", using fallback defaults");
                setFallbackDefaults();
                return;
            }

            ObjectMapper mapper = new ObjectMapper();
            InputStream inputStream = resource.getInputStream();
            Map<String, Object> config = mapper.readValue(inputStream, Map.class);

            defaultLatitude = (String) config.get("latitude");
            defaultLongitude = (String) config.get("longitude");
            defaultZoom = (String) config.get("zoom");
            defaultWidth = (Integer) config.get("width");
            defaultHeight = (Integer) config.get("height");
            defaultShowNames = (Boolean) config.get("showNames");

            log.info("Successfully loaded map config for port: " + portName +
                    " (lat: " + defaultLatitude + ", lon: " + defaultLongitude +
                    ", zoom: " + defaultZoom + ")");
        } catch (Exception e) {
            log.severe("Error loading map config: " + e.getMessage());
            setFallbackDefaults();
        }
    }

    private void setFallbackDefaults() {
        defaultLatitude = "54.79615";
        defaultLongitude = "18.41844";
        defaultZoom = "17";
        defaultWidth = 1500;
        defaultHeight = 700;
        defaultShowNames = true;
    }

    public byte[] captureMapScreenshot() throws IOException {
        return captureMapScreenshot(defaultLatitude, defaultLongitude, defaultZoom,
                defaultWidth, defaultHeight, defaultShowNames);
    }

    public byte[] captureMapScreenshot(String latitude, String longitude, String zoom,
                                       int width, int height, boolean showNames) throws IOException {
        String htmlContent = getHtmlContent(latitude, longitude, zoom, width, height, showNames);

        // Save HTML to temporary file
        File tempHtmlFile = File.createTempFile("vesselfinder_map_", ".html");
        tempHtmlFile.deleteOnExit();
        Files.writeString(tempHtmlFile.toPath(), htmlContent);

        WebDriver driver = getWebDriver(width, height);

        try {
            String fileUrl = "file:///" + tempHtmlFile.getAbsolutePath().replace("\\", "/");
            driver.get(fileUrl);

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(30));
            wait.until(webDriver -> {
                Object result = ((JavascriptExecutor) webDriver).executeScript(
                        "return document.querySelector('iframe#vesselfinder') !== null;"
                );
                return result != null && (Boolean) result;
            });

            driver.switchTo().frame("vesselfinder");

            try {
                wait.until(d -> (Boolean) ((JavascriptExecutor) d).executeScript(
                        checkIfCanvasStoppedLoading()
                ));
            } catch (Exception e) {
                log.warning("Map elements not found inside iframe: " + e.getMessage());
            }
            return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
        } catch (Exception e) {
            log.severe("Error capturing screenshot: " + e.getMessage());
            throw new IOException("Failed to capture screenshot", e);
        } finally {
            driver.quit();
        }
    }

    @NotNull
    private static WebDriver getWebDriver(int width, int height) {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments(String.format("--window-size=%d,%d", width - HORIZONTAL_GUI_OFFSET, height + 150));
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-blink-features=AutomationControlled");
        options.addArguments("--user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");

        return new ChromeDriver(options);
    }

    @NotNull
    private static String getHtmlContent(String latitude, String longitude, String zoom, int width, int height, boolean showNames) {
        return String.format("""
                <!DOCTYPE html>
                <html>
                <head>
                  <meta charset="UTF-8">
                  <style>
                    body { margin: 0; padding: 0; overflow: hidden; }
                  </style>
                </head>
                <body>
                  <script type="text/javascript">
                    var width="%d";
                    var height="%d";
                    var latitude="%s";
                    var longitude="%s";
                    var zoom="%s";
                    var names=%s;
                  </script>
                  <script type="text/javascript" src="https://www.vesselfinder.com/aismap.js"></script>
                </body>
                </html>
                """, width, height, latitude, longitude, zoom, showNames);
    }

    private static String checkIfCanvasStoppedLoading() {
        return "const canvas = document.querySelector('canvas');" +
                "if (!canvas || canvas.width === 0) return false;" +

                "if (!window._lastResourceCount) {" +
                "  window._lastResourceCount = performance.getEntriesByType('resource').length;" +
                "  return false;" +
                "}" +

                "const currentCount = performance.getEntriesByType('resource').length;" +

                "if (currentCount === window._lastResourceCount) {" +
                "  return true;" +
                "}" +

                "window._lastResourceCount = currentCount;" +
                "return false;";
    }
}
