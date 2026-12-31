package com.yowpainter.config;

import com.yowpainter.modules.artist.domain.model.Artist;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PendingArtistGuardTest {

    private final PendingArtistGuard guard = new PendingArtistGuard();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private boolean allowed(String status, String method) throws Exception {
        Artist artist = new Artist();
        artist.setStatus(status);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(artist, null, List.of()));
        return guard.preHandle(new MockHttpServletRequest(method, "/api/artworks"),
                new MockHttpServletResponse(), new Object());
    }

    @Test
    void unPeintreNonVerifiePeutConsulterMaisPasEcrire() throws Exception {
        assertThat(allowed("ORGANIZATION_VALIDATION_REQUIRED", "GET")).isTrue();
        assertThat(allowed("ORGANIZATION_VALIDATION_REQUIRED", "POST")).isFalse();
        assertThat(allowed("ORGANIZATION_REJECTED", "PUT")).isFalse();
        assertThat(allowed("ACTIVE", "DELETE")).isTrue();
    }
}
