package com.yowpainter.modules.event.infrastructure.adapter.in.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.infrastructure.adapter.in.web.dto.RegisterRequest;
import com.yowpainter.modules.event.domain.model.EventType;
import com.yowpainter.modules.event.infrastructure.adapter.in.web.dto.EventCreateRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.AutoConfigureJson;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import java.math.BigDecimal;
import java.time.Instant;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureJson
@ActiveProfiles("test")
class EventControllerTest {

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
        artistSlug = "event-artist-" + identity;
        artistToken = register("evt-artist-" + identity + "@example.test", UserRole.ROLE_ARTIST, "Event Artist", artistSlug);
        otherArtistToken = register("evt-other-" + identity + "@example.test", UserRole.ROLE_ARTIST, "Other Event Artist", "event-other-" + identity);
        buyerToken = register("evt-buyer-" + identity + "@example.test", UserRole.ROLE_BUYER, "Event Buyer", "event-buyer-" + identity);
    }

    @Test
    void publicEventReadsExposeListingsSearchDetailsAndLocations() throws Exception {
        CreatedEvent event = createEvent("Controller Exhibition", 8, BigDecimal.ZERO);

        mockMvc.perform(get("/api/public/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Controller Exhibition")));
        mockMvc.perform(get("/api/public/artists/{artistId}/events", event.artistId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Controller Exhibition")));
        mockMvc.perform(get("/api/v1/public/{slug}/events", artistSlug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Controller Exhibition")));
        mockMvc.perform(get("/api/public/events/{id}", event.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Controller Exhibition"));
        mockMvc.perform(get("/api/public/events/search").param("q", "Controller Exhibition"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Controller Exhibition")));
        mockMvc.perform(get("/api/public/events/metadata/locations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItem("Test Hall")));
    }

    @Test
    void artistCanCreateListUpdateAndCancelOnlyTheirEvents() throws Exception {
        mockMvc.perform(post("/api/events")
                        .header("Authorization", artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"type\":null,\"startDateTime\":null,\"endDateTime\":null}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(eventRequest("Unauthorized Event", 4, BigDecimal.ZERO))))
                .andExpect(status().isForbidden());

        CreatedEvent event = createEvent("Owned Event", 6, BigDecimal.ZERO);
        mockMvc.perform(get("/api/events/me").header("Authorization", artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Owned Event")));
        mockMvc.perform(get("/api/events/me").header("Authorization", buyerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/events/{id}", event.id())
                        .header("Authorization", artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(eventRequest("Updated Event", 6, BigDecimal.ZERO))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Event"));
        mockMvc.perform(put("/api/events/{id}", event.id())
                        .header("Authorization", otherArtistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(eventRequest("Not Owner", 6, BigDecimal.ZERO))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Non autorise"));
        mockMvc.perform(delete("/api/events/{id}", event.id()).header("Authorization", otherArtistToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/events/{id}", event.id()).header("Authorization", artistToken))
                .andExpect(status().isOk());
    }

    @Test
    void reservationsCheckoutAndTicketValidationEnforceServiceRules() throws Exception {
        CreatedEvent event = createEvent("Free Reservation Event", 1, BigDecimal.ZERO);

        MvcResult reservationResult = mockMvc.perform(post("/api/events/{eventId}/reservations", event.id())
                        .header("Authorization", buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.qrCodeData").isNotEmpty())
                .andReturn();
        JsonNode reservation = objectMapper.readTree(reservationResult.getResponse().getContentAsString());
        String reservationId = reservation.get("id").asText();
        String qrCodeData = reservation.get("qrCodeData").asText();

        mockMvc.perform(get("/api/events/reservations/me").header("Authorization", buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(reservationId)));
        mockMvc.perform(get("/api/events/{id}/reservations", event.id()).header("Authorization", artistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(reservationId)));
        mockMvc.perform(get("/api/events/{id}/reservations", event.id()).header("Authorization", otherArtistToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/events/{eventId}/reservations", event.id())
                        .header("Authorization", buyerToken))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/events/{eventId}/reservations", event.id())
                        .header("Authorization", otherArtistToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Plus de places disponibles"));

        mockMvc.perform(post("/api/events/reservations/{id}/checkout", reservationId)
                        .header("Authorization", buyerToken)
                        .param("phoneNumber", "+237600000000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cet événement est gratuit"));
        mockMvc.perform(post("/api/events/tickets/validate")
                        .header("Authorization", artistToken)
                        .param("qrCodeData", qrCodeData))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scanned").value(true));
        mockMvc.perform(post("/api/events/tickets/validate")
                        .header("Authorization", artistToken)
                        .param("qrCodeData", qrCodeData))
                .andExpect(status().isBadRequest());
    }

    private CreatedEvent createEvent(String name, int capacity, BigDecimal price) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/events")
                        .header("Authorization", artistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(eventRequest(name, capacity, price))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return new CreatedEvent(response.get("id").asText(), response.get("artistId").asText());
    }

    private EventCreateRequest eventRequest(String name, int capacity, BigDecimal price) {
        return EventCreateRequest.builder()
                .name(name)
                .description("A controller test event")
                .startDateTime(Instant.parse("2035-06-01T10:00:00Z"))
                .endDateTime(Instant.parse("2035-06-01T13:00:00Z"))
                .location("Test Hall")
                .type(EventType.EXHIBITION)
                .maxCapacity(capacity)
                .ticketPrice(price)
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
            artist.setOrganizationId(java.util.UUID.randomUUID());
            artistRepository.save(artist);
        }
        return "Bearer " + response.get("accessToken").asText();
    }

    private record CreatedEvent(String id, String artistId) {
    }
}
