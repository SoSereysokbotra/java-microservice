package dev.khmercraft.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "khmercraft.gateway.legacy")
public class LegacyUpstreamProperties {

    private String uri = "http://localhost:3001";

    public String getUri() {
        return uri;
    }

    public void setUri(String uri) {
        this.uri = uri;
    }
}
