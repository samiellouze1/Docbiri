package com.docbiri.api;

import com.docbiri.api.reel.api.UploadProperties;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(UploadProperties.class)
public class ApiConfiguration {
    @Bean
    Clock systemClock() {
        return Clock.systemUTC();
    }
}
