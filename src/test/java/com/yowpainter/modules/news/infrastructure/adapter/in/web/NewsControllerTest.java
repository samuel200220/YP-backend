package com.yowpainter.modules.news.infrastructure.adapter.in.web;

import com.yowpainter.modules.news.application.service.NewsService;
import com.yowpainter.modules.news.domain.model.NewsMediaType;
import com.yowpainter.modules.news.infrastructure.adapter.in.web.dto.NewsResponse;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@ActiveProfiles("test")
class NewsControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private NewsService newsService;
    @MockitoBean private AuthenticatedUserResolver userResolver;

    @Test
    void artistNewsFeedIsPublic() throws Exception {
        when(newsService.getNewsByArtistSlug("atelier")).thenReturn(List.of(
                NewsResponse.builder().title("New work").comment("Freshly painted").build()));

        mockMvc.perform(get("/api/v1/public/atelier/news"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("New work"));
        verify(newsService).getNewsByArtistSlug("atelier");
    }

    @Test
    @WithMockUser(roles = "ARTIST")
    void artistCanListCreateUpdateAndDeleteOwnNews() throws Exception {
        UUID id = UUID.randomUUID();
        when(userResolver.requireEmail(any())).thenReturn("artist@example.com");
        when(newsService.getMyNews("artist@example.com")).thenReturn(List.of());
        when(newsService.createNews(eq("artist@example.com"), any())).thenReturn(
                NewsResponse.builder().title("Studio update").build());
        when(newsService.updateNews(eq(id), eq("artist@example.com"), any())).thenReturn(
                NewsResponse.builder().title("Updated").build());

        mockMvc.perform(get("/api/news/me")
                        .with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST")))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(post("/api/news").with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))
                        .contentType(MediaType.APPLICATION_JSON).content(validNewsJson()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.title").value("Studio update"));
        mockMvc.perform(put("/api/news/" + id).with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))
                        .contentType(MediaType.APPLICATION_JSON).content(validNewsJson()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Updated"));
        mockMvc.perform(delete("/api/news/" + id)
                .with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))).andExpect(status().isNoContent());

        verify(newsService).getMyNews("artist@example.com");
        verify(newsService).createNews(eq("artist@example.com"), any());
        verify(newsService).updateNews(eq(id), eq("artist@example.com"), any());
        verify(newsService).deleteNews(id, "artist@example.com");
    }

    @Test
    @WithMockUser(roles = "ARTIST")
    void createAndUpdateValidateRequiredContentAndMedia() throws Exception {
        UUID id = UUID.randomUUID();
        String invalidImageNews = "{\"comment\":\"News\",\"mediaType\":\"IMAGE\"}";
        mockMvc.perform(post("/api/news").with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))
                        .contentType(MediaType.APPLICATION_JSON).content(invalidImageNews))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/news/" + id).with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))
                        .contentType(MediaType.APPLICATION_JSON).content(
                        "{\"comment\":\"\",\"mediaType\":\"VIDEO\",\"videoUrl\":\"\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(newsService);
    }

    @Test
    @WithMockUser(roles = "BUYER")
    void artistNewsManagementRequiresArtistRole() throws Exception {
        UUID id = UUID.randomUUID();
        mockMvc.perform(get("/api/news/me").with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/news").with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))
                        .contentType(MediaType.APPLICATION_JSON).content(validNewsJson()))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/news/" + id).with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))
                        .contentType(MediaType.APPLICATION_JSON).content(validNewsJson()))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/news/" + id)
                .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))).andExpect(status().isForbidden());
    }

    @Test
    void privateNewsManagementRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/news/me")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/news").contentType(MediaType.APPLICATION_JSON).content(validNewsJson()))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/news/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(validNewsJson()))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/news/" + UUID.randomUUID())).andExpect(status().isForbidden());
    }

    private String validNewsJson() {
        return "{\"title\":\"Studio update\",\"comment\":\"New collection is ready\","
                + "\"mediaType\":\"IMAGE\",\"imageUrl\":\"https://example.test/work.jpg\"}";
    }
}
