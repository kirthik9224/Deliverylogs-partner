package com.deliverylog.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Cors cors = new Cors();
    private Integrations integrations = new Integrations();
    private String cronSecret = "";

    public String getCronSecret() { return cronSecret; }
    public void setCronSecret(String cronSecret) { this.cronSecret = cronSecret; }

    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }

    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }

    public Integrations getIntegrations() { return integrations; }
    public void setIntegrations(Integrations integrations) { this.integrations = integrations; }

    public static class Jwt {
        private String secret;
        private long accessExpirationMs = 86400000L;
        private long refreshExpirationMs = 604800000L;

        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }

        public long getAccessExpirationMs() { return accessExpirationMs; }
        public void setAccessExpirationMs(long accessExpirationMs) { this.accessExpirationMs = accessExpirationMs; }

        public long getRefreshExpirationMs() { return refreshExpirationMs; }
        public void setRefreshExpirationMs(long refreshExpirationMs) { this.refreshExpirationMs = refreshExpirationMs; }
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");

        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Integrations {
        private String mode = "demo";
        private String zomatoApiKey = "";
        private String swiggyApiKey = "";
        private String amazonApiKey = "";

        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }

        public String getZomatoApiKey() { return zomatoApiKey; }
        public void setZomatoApiKey(String zomatoApiKey) { this.zomatoApiKey = zomatoApiKey; }

        public String getSwiggyApiKey() { return swiggyApiKey; }
        public void setSwiggyApiKey(String swiggyApiKey) { this.swiggyApiKey = swiggyApiKey; }

        public String getAmazonApiKey() { return amazonApiKey; }
        public void setAmazonApiKey(String amazonApiKey) { this.amazonApiKey = amazonApiKey; }
    }
}
