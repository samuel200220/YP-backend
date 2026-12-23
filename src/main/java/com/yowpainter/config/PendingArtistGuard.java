package com.yowpainter.config;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.util.Set;

/**
 * Un peintre que le super admin n'a pas encore valide (ou qu'il a refuse) peut se connecter et
 * consulter, mais ne peut rien creer, modifier ni supprimer.
 */
@Configuration
public class PendingArtistGuard implements WebMvcConfigurer, HandlerInterceptor {

    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this)
                .addPathPatterns("/api/**")
                // Connexion, contenus publics et photo de profil choisie a l'inscription.
                .excludePathPatterns("/api/auth/**", "/api/public/**", "/api/v1/public/**",
                        "/api/me/profile-picture", "/api/payment/callback",
                        "/api/artist/provisioning/business-actor",
                        "/api/artist/provisioning/organization");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (READ_METHODS.contains(request.getMethod())
                || authentication == null
                || !(authentication.getPrincipal() instanceof Artist artist)
                || ArtistRegistrationStatus.ACTIVE.equalsIgnoreCase(artist.getStatus())) {
            return true;
        }
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"message\":\"Votre compte peintre doit d'abord etre verifie par un administrateur\"}");
        return false;
    }
}
