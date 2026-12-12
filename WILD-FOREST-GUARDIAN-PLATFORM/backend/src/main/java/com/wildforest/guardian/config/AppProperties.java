package com.wildforest.guardian.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private Jwt jwt = new Jwt();
    private Storage storage = new Storage();
    private Ai ai = new Ai();
    private Cors cors = new Cors();
    private Demo demo = new Demo();
    private Sensitive sensitive = new Sensitive();

    @Data
    public static class Jwt {
        private String secret;
        private long ttlHours = 8;
    }

    @Data
    public static class Storage {
        private String dir = "data/uploads";
        private long maxBytes = 20 * 1024 * 1024;
    }

    @Data
    public static class Ai {
        private String baseUrl = "http://localhost:8096";
        private int timeoutSeconds = 60;
    }

    @Data
    public static class Cors {
        private String allowedOrigins = "http://localhost:5190";
    }

    @Data
    public static class Demo {
        private boolean seed = true;
        private String adminPassword = "Admin#12345";
        private String officerPassword = "Officer#12345";
        private String researcherPassword = "Researcher#12345";
        private String fieldPassword = "Field#12345";
        private String auditorPassword = "Auditor#12345";
    }

    @Data
    public static class Sensitive {
        private double gridDegrees = 0.05;
    }
}
