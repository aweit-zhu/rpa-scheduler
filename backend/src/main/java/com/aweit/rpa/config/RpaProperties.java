package com.aweit.rpa.config;

import java.nio.file.Path;
import java.time.ZoneId;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rpa")
public record RpaProperties(
        String supplierBaseUrl,
        Path screenshotDir,
        ZoneId zone,
        Browser browser) {

    public record Browser(boolean headless, String channel) {

        public boolean useInstalledBrowser() {
            return channel != null && !channel.isBlank();
        }
    }
}
