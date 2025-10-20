package pl.inero.seatech.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

@Configuration
public class StaticResourceConfiguration implements WebMvcConfigurer {

    @Value("${seatech.port-name}")
    private String portName;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler(getResourcePath("/static/public"), getResourcePath("/map"))
                .addResourceLocations(getResourceLocation("/static/public"), getResourceLocation("/map"))
                .setCachePeriod(3600)
                .resourceChain(true)
                .addResolver(new PathResourceResolver());
    }

    private String getResourcePath(String base) {
        return base + "/" + portName + "/**";
    }

    private String getResourceLocation(String base) {
        return "classpath:" + base + "/" + portName + "/";
    }
}
