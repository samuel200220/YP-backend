package com.yowpainter.modules.admin.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.payment.application.service.PaymentService;
import com.yowpainter.modules.payment.infrastructure.adapter.in.web.dto.PaymentResponse;
import com.yowpainter.modules.shop.domain.model.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    /** Schema d'un peintre : uniquement des chiffres hexadecimaux et des soulignes (jamais du texte libre). */
    private static final java.util.regex.Pattern TENANT_SCHEMA = java.util.regex.Pattern.compile("tenant_[0-9a-f_]+");

    private final ArtistRepositoryPort artistRepository;
    private final AppUserRepositoryPort userRepository;
    private final JdbcTemplate jdbc;
    private final PaymentService paymentService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.yowpainter.modules.search.application.service.YowYobSearchSyncService searchSyncService;

    public List<Map<String, Object>> getAllTenants() {
        return artistRepository.findAll().stream().map(artist -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", artist.getId());
            map.put("name", artist.getArtistName() != null ? artist.getArtistName() : artist.getFirstName() + " " + artist.getLastName());
            map.put("slug", artist.getSlug());
            map.put("status", artist.getStatus());
            map.put("email", artist.getEmail());
            map.put("organizationId", artist.getOrganizationId());
            return map;
        }).collect(Collectors.toList());
    }

    @Transactional
    public void updateTenantStatus(UUID id, String status) {
        Artist artist = artistRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Artiste non trouvé"));
        artist.setStatus(status);
        Artist saved = artistRepository.save(artist);
        if (searchSyncService != null) {
            searchSyncService.syncArtist(saved);
        }
    }

    public List<Map<String, Object>> getAllUsers() {
        return userRepository.findAll().stream().map(user -> Map.of(
                "id", (Object) user.getId(),
                "email", (Object) user.getEmail(),
                "firstName", (Object) (user.getFirstName() != null ? user.getFirstName() : ""),
                "lastName", (Object) (user.getLastName() != null ? user.getLastName() : ""),
                "role", (Object) user.getRole().name(),
                "createdAt", (Object) user.getCreatedAt()
        )).collect(Collectors.toList());
    }

    @Transactional
    public void deleteUser(UUID id) {
        if (!userRepository.existsById(id)) {
            throw new IllegalArgumentException("Utilisateur non trouvé");
        }
        userRepository.deleteById(id);
        if (searchSyncService != null) {
            searchSyncService.deleteArtist(id);
        }
    }

    /**
     * Supprime definitivement un peintre (demande en attente, refusee ou compte actif) :
     * son compte, ses fiches et roadmaps, son portefeuille et son espace (schema) d'oeuvres.
     * Tout est dans une seule transaction : en cas d'echec, rien n'est supprime.
     */
    @Transactional
    public void deleteArtist(UUID id) {
        Artist artist = artistRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Artiste non trouvé"));

        // Lignes qui referencent le compte sans suppression en cascade : elles bloqueraient la suppression.
        jdbc.update("DELETE FROM public.refresh_token WHERE user_id = ?", id);
        jdbc.update("DELETE FROM public.chat_message WHERE sender_id = ? OR recipient_id = ?", id, id);
        jdbc.update("DELETE FROM public.chat_room WHERE sender_id = ? OR recipient_id = ?", id, id);
        jdbc.update("DELETE FROM public.notification WHERE user_id = ?", id);
        jdbc.update("DELETE FROM public.subscription WHERE artist_id = ?", id);
        for (String table : List.of("artwork_comment", "artwork_like")) {
            List<String> schemas = jdbc.queryForList(
                "SELECT table_schema FROM information_schema.tables WHERE table_name = ?", String.class, table);
            for (String schema : schemas) {
                if ("public".equals(schema) || TENANT_SCHEMA.matcher(schema).matches()) {
                    jdbc.update("DELETE FROM \"" + schema + "\".\"" + table + "\" WHERE user_id = ?", id);
                }
            }
        }

        UUID tenantId = artist.getTenantId();
        userRepository.deleteById(id);

        // Espace du peintre : on ne supprime que le schema qui porte exactement son identifiant.
        if (tenantId != null) {
            String schema = "tenant_" + tenantId.toString().replace('-', '_').toLowerCase();
            if (TENANT_SCHEMA.matcher(schema).matches()) {
                jdbc.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            }
        }
        log.info("Peintre {} supprime par un administrateur", id);
    }

    public Map<String, Object> getGlobalStats() {
        long totalTenants = artistRepository.count();
        long totalUsers = userRepository.count();

        List<PaymentResponse> payments = paymentService.getAllPlatformPayments();
        BigDecimal totalSalesVolume = BigDecimal.ZERO;
        long succeededCount = 0;
        long pendingCount = 0;
        for (PaymentResponse p : payments) {
            if (p.getStatus() == PaymentStatus.SUCCEEDED) {
                succeededCount++;
                if (p.getAmount() != null) {
                    totalSalesVolume = totalSalesVolume.add(p.getAmount());
                }
            } else if (p.getStatus() == PaymentStatus.PENDING) {
                pendingCount++;
            }
        }
        BigDecimal estimatedCommission = totalSalesVolume.multiply(new BigDecimal("0.10"));

        Map<String, Object> stats = new HashMap<>();
        stats.put("total_tenants", totalTenants);
        stats.put("total_users", totalUsers);
        stats.put("total_sales_volume", totalSalesVolume);
        stats.put("estimated_platform_revenue", estimatedCommission);
        stats.put("payments_succeeded", succeededCount);
        stats.put("payments_pending", pendingCount);
        stats.put("active_subscriptions", totalTenants);
        return stats;
    }
}
