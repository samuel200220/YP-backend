package com.yowpainter.modules.admin.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.payment.application.service.PaymentService;
import com.yowpainter.modules.payment.infrastructure.adapter.in.web.dto.PaymentResponse;
import com.yowpainter.modules.shop.domain.model.PaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final ArtistRepositoryPort artistRepository;
    private final AppUserRepositoryPort userRepository;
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
