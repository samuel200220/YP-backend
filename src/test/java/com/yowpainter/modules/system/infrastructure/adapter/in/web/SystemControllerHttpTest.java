package com.yowpainter.modules.system.infrastructure.adapter.in.web;

import com.yowpainter.shared.security.KernelJwtAuthenticationConverter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SystemController.class)
@Import(SystemControllerHttpTest.TestSecurityConfiguration.class)
class SystemControllerHttpTest {

    private final MockMvc mockMvc;

    @MockitoBean
    private KernelJwtAuthenticationConverter jwtAuthenticationConverter;

    @Autowired
    SystemControllerHttpTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    void healthReportsUpAndTimestamp() throws Exception {
        mockMvc.perform(get("/api/system/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.timestamp").value(matchesPattern("\\d{4}-\\d{2}-\\d{2}T.*")));
    }

    @Test
    void versionReturnsBuildMetadata() throws Exception {
        mockMvc.perform(get("/api/system/version"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("1.0.0-RELEASE"))
                .andExpect(jsonPath("$.env").value("PROD-READY"));
    }

    @Test
    void pingReturnsPong() throws Exception {
        mockMvc.perform(get("/api/system/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value("pong"));
    }

    @Test
    void metricsExposeRuntimeCounters() throws Exception {
        mockMvc.perform(get("/api/system/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uptime").value(matchesPattern("\\d+s")))
                .andExpect(jsonPath("$.heap_usage").value(matchesPattern("\\d+MB")))
                .andExpect(jsonPath("$.heap_allocated").value(matchesPattern("\\d+MB")))
                .andExpect(jsonPath("$.heap_max").value(matchesPattern("\\d+MB")))
                .andExpect(jsonPath("$.available_processors").isNumber());
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebSecurity
    static class TestSecurityConfiguration {
        @Bean
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            return http.csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                    .build();
        }
    }
}
