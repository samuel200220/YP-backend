package com.yowpainter.modules.file.infrastructure.adapter.in.web;

import com.yowpainter.modules.file.application.service.FileService;
import com.yowpainter.modules.file.infrastructure.adapter.in.web.dto.FileResponseDto;
import com.yowpainter.shared.kernel.port.KernelFilePort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(FileControllerTest.PublicFileSecurityConfiguration.class)
class FileControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private FileService fileService;

    @Test
    void authenticatedUserCanUploadFileWithDefaultAndExplicitDocumentTypes() throws Exception {
        UUID fileId = UUID.randomUUID();
        when(fileService.uploadFile(any(), anyString(), eq("kernel-token")))
                .thenReturn(FileResponseDto.builder().id(fileId).fileName("art.png")
                        .contentType("image/png").downloadUrl("https://files.test/" + fileId).build());
        MockMultipartFile file = new MockMultipartFile("file", "art.png", "image/png", "image".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/files").file(file).with(kernelAuthentication()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(fileId.toString()));
        mockMvc.perform(multipart("/api/files").file(file).param("documentType", "ARTWORK").with(kernelAuthentication()))
                .andExpect(status().isCreated());

        verify(fileService).uploadFile(any(), eq("GENERAL"), eq("kernel-token"));
        verify(fileService).uploadFile(any(), eq("ARTWORK"), eq("kernel-token"));
    }

    @Test
    void uploadRequiresAuthenticationAndAFilePart() throws Exception {
        mockMvc.perform(multipart("/api/files")
                        .file(new MockMultipartFile("file", "x.txt", "text/plain", new byte[]{1})))
                        .andExpect(status().isBadRequest());
        mockMvc.perform(multipart("/api/files").with(kernelAuthentication()))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(fileService);
    }

    @Test
    void authenticatedUserCanDownloadAndForwardRangeHeadersWithoutHopByHopHeaders() throws Exception {
        UUID fileId = UUID.randomUUID();
        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.setContentType(MediaType.TEXT_PLAIN);
        responseHeaders.set("X-File-Version", "v2");
        responseHeaders.set(HttpHeaders.CONNECTION, "keep-alive");
        when(fileService.downloadFileStream(eq(fileId), any(HttpHeaders.class), eq("kernel-token")))
                .thenReturn(new KernelFilePort.DownloadStreamView(
                        new ByteArrayResource("sample data".getBytes(StandardCharsets.UTF_8)),
                        HttpStatus.PARTIAL_CONTENT,
                        responseHeaders));

        mockMvc.perform(get("/api/files/" + fileId).header(HttpHeaders.RANGE, "bytes=0-5").with(kernelAuthentication()))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("X-File-Version", "v2"))
                .andExpect(header().doesNotExist(HttpHeaders.CONNECTION))
                .andExpect(content().string("sample data"));

        verify(fileService).downloadFileStream(eq(fileId), argThat(headers ->
                headers != null && "bytes=0-5".equals(headers.getFirst(HttpHeaders.RANGE))), eq("kernel-token"));
    }

    @Test
    void fileDownloadIsPublic() throws Exception {
        UUID fileId = UUID.randomUUID();
        when(fileService.downloadFileStream(eq(fileId), any(HttpHeaders.class), isNull()))
                .thenReturn(new KernelFilePort.DownloadStreamView(
                        new ByteArrayResource("public file".getBytes(StandardCharsets.UTF_8)),
                        HttpStatus.OK,
                        new HttpHeaders()));

        mockMvc.perform(get("/api/files/" + fileId)).andExpect(status().isOk())
                .andExpect(content().string("public file"));
        verify(fileService).downloadFileStream(eq(fileId), any(HttpHeaders.class), isNull());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class PublicFileSecurityConfiguration {
        @Bean
        @Order(-1)
        SecurityFilterChain publicFileEndpoints(HttpSecurity http) throws Exception {
            http.securityMatcher("/api/files/**")
                    .csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
            return http.build();
        }
    }

    private RequestPostProcessor kernelAuthentication() {
        Jwt credentials = new Jwt("kernel-token", Instant.EPOCH, Instant.EPOCH.plusSeconds(60),
                Map.of("alg", "none"), Map.of("sub", "test-user"));
        return authentication(new UsernamePasswordAuthenticationToken(
                "test-user", credentials, AuthorityUtils.createAuthorityList("ROLE_USER")));
    }
}
