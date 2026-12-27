package com.yowpainter.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({KernelProperties.class, KernelKafkaProperties.class, YowYobSearchProperties.class})
public class KernelPropertiesConfig {
}
