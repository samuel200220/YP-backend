package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web;

import com.yowpainter.modules.knowledge.application.service.KnowledgeTaxonomyService;
import com.yowpainter.config.RestExceptionHandler;
import com.yowpainter.shared.security.KernelJwtAuthenticationConverter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.NoSuchElementException;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(KnowledgeTaxonomyController.class)
@Import({RestExceptionHandler.class, KnowledgeTaxonomyControllerHttpTest.MethodSecurityConfiguration.class})
class KnowledgeTaxonomyControllerHttpTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    private final MockMvc mockMvc;

    @MockitoBean
    private KnowledgeTaxonomyService taxonomyService;

    @MockitoBean
    private KernelJwtAuthenticationConverter jwtAuthenticationConverter;

    @Autowired
    KnowledgeTaxonomyControllerHttpTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    void publicTaxonomyMappingsExposeFlatAndTreeCategoriesAndSlugLookups() throws Exception {
        mockMvc.perform(get("/api/public/knowledge/categories"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/knowledge/categories").param("tree", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/knowledge/categories/watercolor"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/knowledge/tags"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/knowledge/techniques"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/knowledge/techniques/oil-painting"))
                .andExpect(status().isOk());

        verify(taxonomyService).listCategories();
        verify(taxonomyService).getCategoryTree();
        verify(taxonomyService).getCategoryBySlug("watercolor");
        verify(taxonomyService).listTags();
        verify(taxonomyService).listTechniques();
        verify(taxonomyService).getTechniqueBySlug("oil-painting");
    }

    @Test
    void administratorCanCreateUpdateAndDeleteEveryTaxonomyResource() throws Exception {
        var administrator = user("admin").roles("ADMIN");
        String category = """
                {"name":"Watercolor","slug":"watercolor"}
                """;
        String tag = """
                {"name":"Brushwork"}
                """;
        String technique = """
                {"name":"Oil painting","level":"BEGINNER"}
                """;

        mockMvc.perform(post("/api/admin/knowledge/categories").with(administrator)
                        .contentType(MediaType.APPLICATION_JSON).content(category))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/admin/knowledge/categories/" + ID).with(administrator)
                        .contentType(MediaType.APPLICATION_JSON).content(category))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/knowledge/categories/" + ID).with(administrator))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/admin/knowledge/tags").with(administrator)
                        .contentType(MediaType.APPLICATION_JSON).content(tag))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/admin/knowledge/tags/" + ID).with(administrator)
                        .contentType(MediaType.APPLICATION_JSON).content(tag))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/knowledge/tags/" + ID).with(administrator))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/admin/knowledge/techniques").with(administrator)
                        .contentType(MediaType.APPLICATION_JSON).content(technique))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/admin/knowledge/techniques/" + ID).with(administrator)
                        .contentType(MediaType.APPLICATION_JSON).content(technique))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/knowledge/techniques/" + ID).with(administrator))
                .andExpect(status().isNoContent());

        verify(taxonomyService).createCategory(any());
        verify(taxonomyService).updateCategory(eq(ID), any());
        verify(taxonomyService).deleteCategory(ID);
        verify(taxonomyService).createTag(any());
        verify(taxonomyService).updateTag(eq(ID), any());
        verify(taxonomyService).deleteTag(ID);
        verify(taxonomyService).createTechnique(any());
        verify(taxonomyService).updateTechnique(eq(ID), any());
        verify(taxonomyService).deleteTechnique(ID);
    }

    @Test
    void taxonomyAdministrationRejectsOtherRolesAndInvalidRequests() throws Exception {
        mockMvc.perform(post("/api/admin/knowledge/categories")
                        .with(user("artist").roles("ARTIST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New category\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/knowledge/categories")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());

        when(taxonomyService.getCategoryBySlug("missing"))
                .thenThrow(new NoSuchElementException("missing category"));
        mockMvc.perform(get("/api/public/knowledge/categories/missing"))
                .andExpect(status().isNotFound());
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableMethodSecurity
    @EnableWebSecurity
    static class MethodSecurityConfiguration {
        @Bean
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            return http.csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                    .build();
        }
    }
}
