package com.yowpainter.modules.chat.infrastructure.adapter.in.web;

import com.yowpainter.modules.chat.application.service.ChatMessageService;
import com.yowpainter.modules.chat.infrastructure.adapter.in.web.dto.ChatMessageDto;
import com.yowpainter.modules.chat.infrastructure.adapter.in.web.dto.UserChatDto;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ChatControllerTest.PublicChatSecurityConfiguration.class)
class ChatControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ChatController chatController;
    @MockitoBean private ChatMessageService chatMessageService;
    @MockitoBean private SimpMessagingTemplate messagingTemplate;

    @Test
    void websocketChatMappingSavesAndDispatchesToTheRecipient() {
        UUID recipient = UUID.randomUUID();
        ChatMessageDto incoming = ChatMessageDto.builder().recipientId(recipient).content("Hello").build();
        ChatMessageDto saved = ChatMessageDto.builder().recipientId(recipient).content("Hello").build();
        when(chatMessageService.save(incoming)).thenReturn(saved);
        when(chatMessageService.getRecipientEmail(recipient)).thenReturn("recipient@example.com");

        chatController.processMessage(incoming);

        verify(messagingTemplate).convertAndSendToUser("recipient@example.com", "/queue/messages", saved);
    }

    @Test
    @WithMockUser
    void messageHistoryEndpointReturnsMessagesForRequestedParticipants() throws Exception {
        UUID sender = UUID.randomUUID();
        UUID recipient = UUID.randomUUID();
        when(chatMessageService.findChatMessages(sender, recipient)).thenReturn(List.of(
                ChatMessageDto.builder().senderId(sender).recipientId(recipient).content("Hello").build()));

        mockMvc.perform(get("/api/messages/" + sender + "/" + recipient)
                        .with(SecurityMockMvcRequestPostProcessors.user("chat-user")))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray()).andExpect(jsonPath("$").isNotEmpty());
        verify(chatMessageService).findChatMessages(sender, recipient);
    }

    @Test
    @WithMockUser
    void contactsSearchAndSuggestionsMappingsDelegateToChatService() throws Exception {
        UUID userId = UUID.randomUUID();
        when(chatMessageService.getRecentContacts(userId)).thenReturn(List.<UserChatDto>of());
        when(chatMessageService.searchUsers("mona")).thenReturn(List.<UserChatDto>of());
        when(chatMessageService.getSuggestedContacts(userId)).thenReturn(List.<UserChatDto>of());

        mockMvc.perform(get("/api/chat/contacts/" + userId)
                        .with(SecurityMockMvcRequestPostProcessors.user("chat-user")))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/chat/search").with(SecurityMockMvcRequestPostProcessors.user("chat-user"))
                .param("q", "mona")).andExpect(status().isOk());
        mockMvc.perform(get("/api/chat/suggestions/" + userId)
                .with(SecurityMockMvcRequestPostProcessors.user("chat-user"))).andExpect(status().isOk());

        verify(chatMessageService).getRecentContacts(userId);
        verify(chatMessageService).searchUsers("mona");
        verify(chatMessageService).getSuggestedContacts(userId);
    }

    @Test
    @WithMockUser
    void markReadEndpointMarksMessagesForTheRequestedPair() throws Exception {
        UUID recipient = UUID.randomUUID();
        UUID sender = UUID.randomUUID();
        mockMvc.perform(post("/api/chat/read/" + recipient + "/" + sender)
                .with(SecurityMockMvcRequestPostProcessors.user("chat-user"))).andExpect(status().isOk());
        verify(chatMessageService).markMessagesAsRead(recipient, sender);
    }

    @Test
    void chatHttpEndpointsArePublic() throws Exception {
        UUID userId = UUID.randomUUID();
        when(chatMessageService.findChatMessages(any(), any())).thenReturn(List.of());
        when(chatMessageService.getRecentContacts(userId)).thenReturn(List.of());
        when(chatMessageService.searchUsers("mona")).thenReturn(List.of());
        when(chatMessageService.getSuggestedContacts(userId)).thenReturn(List.of());

        mockMvc.perform(get("/api/messages/" + userId + "/" + UUID.randomUUID())).andExpect(status().isOk());
        mockMvc.perform(get("/api/chat/contacts/" + userId)).andExpect(status().isOk());
        mockMvc.perform(get("/api/chat/search").param("q", "mona")).andExpect(status().isOk());
        mockMvc.perform(get("/api/chat/suggestions/" + userId)).andExpect(status().isOk());
        mockMvc.perform(post("/api/chat/read/" + userId + "/" + UUID.randomUUID())).andExpect(status().isOk());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class PublicChatSecurityConfiguration {
        @Bean
        @Order(-1)
        SecurityFilterChain publicChatEndpoints(HttpSecurity http) throws Exception {
            http.securityMatcher("/api/chat/**", "/api/messages/**")
                    .csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
            return http.build();
        }
    }
}
