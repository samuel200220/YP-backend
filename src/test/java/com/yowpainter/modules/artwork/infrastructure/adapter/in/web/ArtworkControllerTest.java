package com.yowpainter.modules.artwork.infrastructure.adapter.in.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowpainter.modules.artwork.domain.model.ArtworkStatus;
import com.yowpainter.modules.artwork.domain.model.ArtworkStyle;
import com.yowpainter.modules.artwork.domain.model.ArtworkTechnique;
import com.yowpainter.modules.artwork.infrastructure.adapter.in.web.dto.ArtworkCreateRequest;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.infrastructure.adapter.in.web.dto.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.AutoConfigureJson;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureJson
@ActiveProfiles("test")
class ArtworkControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ArtistRepositoryPort artistRepository;

    private String artistSlug;
    private String artistToken;
    private String otherArtistToken;
    private String buyerToken;

    @BeforeEach
    void registerUsers(TestInfo testInfo) throws Exception {
        String identity = Integer.toUnsignedString(testInfo.getTestMethod().orElseThrow().getName().hashCode(), 36);
        artistSlug = "artwork-artist-" + identity;
        artistToken = register("art-artist-" + identity + "@example.test", UserRole.ROLE_ARTIST, "Artwork Artist", artistSlug);
        otherArtistToken = register("art-other-" + identity + "@example.test", UserRole.ROLE_ARTIST, "Other Artist", "artwork-other-" + identity);
        buyerToken = register("art-buyer-" + identity + "@example.test", UserRole.ROLE_BUYER, "Artwork Buyer", "artwork-buyer-" + identity);
    }

    @Test
    void publicArtworkReadsReturnPublishedWorksAndMetadata() throws Exception {
        String artworkId = createArtwork("Controller Landscape");
        publishArtwork(artworkId);

        mockMvc.perform(get("/api/v1/public/{slug}/artworks", artistSlug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", hasItem("Controller Landscape")));
        mockMvc.perform(get("/api/v1/public/{slug}/artworks/{id}", artistSlug, artworkId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Controller Landscape"));
        mockMvc.perform(get("/api/v1/public/{slug}/artworks/search", artistSlug).param("q", "Landscape"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", hasItem("Controller Landscape")));
        mockMvc.perform(get("/api/public/artworks/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", hasItem("Controller Landscape")));
        mockMvc.perform(get("/api/public/artworks/featured"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/artworks/metadata/styles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItem(ArtworkStyle.ABSTRACT.name())));
        mockMvc.perform(get("/api/public/artworks/metadata/techniques"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItem(ArtworkTechnique.OIL.name())));
        mockMvc.perform(get("/api/v1/public/{slug}/artworks/{id}/comments", artistSlug, artworkId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void artistCanUploadCreateListUpdateAndChangeArtworkStatus() throws Exception {
        mockMvc.perform(multipart("/api/artworks/images/upload")
                        .file(new MockMultipartFile("file", "painting.png", "image/png", new byte[]{1, 2, 3}))
                        .header("Authorization", artistToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imageUrl").isNotEmpty());
        mockMvc.perform(multipart("/api/artworks/videos/upload")
                        .file(new MockMultipartFile("file", "painting.mp4", "video/mp4", new byte[]{1, 2, 3}))
                        .header("Authorization", artistToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.videoUrl").isNotEmpty());
        mockMvc.perform(multipart("/api/artworks/videos/upload")
                        .file(new MockMultipartFile("file", "painting.exe", "application/octet-stream", new byte[]{1}))
                        .header("Authorization", artistToken))
                .andExpect(status().isBadRequest());

        String artworkId = createArtwork("Draft for Editing");
        mockMvc.perform(get("/api/artworks/me").header("Authorization", artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", hasItem("Draft for Editing")));

        mockMvc.perform(put("/api/artworks/{id}", artworkId)
                        .header("Authorization", artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(artworkRequest("Edited Artwork"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Edited Artwork"));

        mockMvc.perform(patch("/api/artworks/{id}/status", artworkId)
                        .header("Authorization", artistToken)
                        .param("status", ArtworkStatus.PUBLISHED.name()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/public/{slug}/artworks/{id}", artistSlug, artworkId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(ArtworkStatus.PUBLISHED.name()));
    }

    @Test
    void socialActionsRequireAuthenticationAndPersistCommentsAndLikes() throws Exception {
        String artworkId = createArtwork("Social Artwork");
        publishArtwork(artworkId);

        mockMvc.perform(post("/api/v1/public/{slug}/artworks/{id}/like", artistSlug, artworkId)
                        .header("Authorization", buyerToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/public/{slug}/artworks/{id}/comments", artistSlug, artworkId)
                        .header("Authorization", buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"A thoughtful comment\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("A thoughtful comment"));
        mockMvc.perform(get("/api/v1/public/{slug}/artworks/{id}/comments", artistSlug, artworkId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("A thoughtful comment"));

        mockMvc.perform(post("/api/v1/public/{slug}/artworks/{id}/like", artistSlug, artworkId))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/public/{slug}/artworks/{id}/like", artistSlug, artworkId)
                        .header("Authorization", buyerToken))
                .andExpect(status().isOk());
    }

    @Test
    void artworkValidationOwnershipAndBulkOperationsAreEnforced() throws Exception {
        mockMvc.perform(post("/api/artworks")
                        .header("Authorization", artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"technique\":null,\"style\":null}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/artworks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(artworkRequest("Unauthorized"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/artworks/me").header("Authorization", buyerToken))
                .andExpect(status().isForbidden());

        String artworkId = createArtwork("Owner Only Artwork");
        mockMvc.perform(put("/api/artworks/{id}", artworkId)
                        .header("Authorization", otherArtistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(artworkRequest("Hijacked"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Acces non autorise"));
        mockMvc.perform(patch("/api/artworks/{id}/status", artworkId)
                        .header("Authorization", otherArtistToken)
                        .param("status", ArtworkStatus.PUBLISHED.name()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/artworks/bulk-status")
                        .header("Authorization", artistToken)
                        .param("status", ArtworkStatus.PUBLISHED.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(UUID.fromString(artworkId)))))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/artworks/bulk-delete")
                        .header("Authorization", artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(UUID.fromString(artworkId)))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/public/{slug}/artworks/{id}", artistSlug, artworkId))
                .andExpect(status().isNotFound());
    }

    private String createArtwork(String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/artworks")
                        .header("Authorization", artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(artworkRequest(title))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private void publishArtwork(String id) throws Exception {
        mockMvc.perform(patch("/api/artworks/{id}/status", id)
                        .header("Authorization", artistToken)
                        .param("status", ArtworkStatus.PUBLISHED.name()))
                .andExpect(status().isOk());
    }

    private ArtworkCreateRequest artworkRequest(String title) {
        return ArtworkCreateRequest.builder()
                .title(title)
                .technique(ArtworkTechnique.OIL)
                .style(ArtworkStyle.ABSTRACT)
                .description("A controller test artwork")
                .build();
    }

    private String register(String email, UserRole role, String artistName, String slug) throws Exception {
        RegisterRequest request = RegisterRequest.builder()
                .firstName("Test")
                .lastName("User")
                .email(email)
                .password("Pass123!Word")
                .role(role)
                .artistName(artistName)
                .paintingInfo("Peinture a l'huile, portraits et paysages impressionnistes")
                .slug(slug)
                .build();
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        if (role == UserRole.ROLE_ARTIST) {
            Artist artist = artistRepository.findByEmail(email).orElseThrow();
            artist.setStatus(ArtistRegistrationStatus.ACTIVE);
            artist.setOrganizationId(UUID.randomUUID());
            artistRepository.save(artist);
        }
        return "Bearer " + response.get("accessToken").asText();
    }
}
