package com.yowpainter.modules.artist.domain.model;

import com.yowpainter.modules.auth.domain.model.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "artist", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Artist extends AppUser {

    // Note concernant l'architecture :
    // Puisque l'application utilise schema-per-tenant, chaque tenant possede son propre schema avec ses propres tables.
    // L'artiste qui a son propre tenant verra son tuple dans la table `artist` du schema courant.
    // Les visiteurs/acheteurs voient un tenant et s'identifient aussi dans le meme schema ou globalement.

    @Column(unique = true, nullable = false)
    private String slug;

    @Column(name = "artist_name", nullable = false)
    private String artistName;

    private String bannerUrl;
    private String location;
    private String status;

    // L'ID du tenant (pour des raisons de tracabilite globale au cas ou la donnee fuit du schema, 
    // ou si on consolide a terme) peut etre ajoute ici.
    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "kernel_actor_id")
    private UUID kernelActorId;

    @Column(name = "payout_phone")
    private String payoutPhone;

    @Column(name = "payout_network")
    private String payoutNetwork;

    /** Specialites separees par des virgules (ex: "Peinture a l'huile,Aquarelle"). */
    @Column(columnDefinition = "TEXT")
    private String specialties;

    /** Coordonnees pour la carte interactive des peintres (WGS84). */
    private Double latitude;
    private Double longitude;

    public List<String> getSpecialtyList() {
        if (specialties == null || specialties.isBlank()) {
            return List.of();
        }
        return Arrays.stream(specialties.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public void setSpecialtyList(List<String> values) {
        this.specialties = values == null || values.isEmpty() ? null
                : String.join(",", values.stream()
                        .filter(v -> v != null && !v.isBlank())
                        .map(v -> v.trim().replace(",", " "))
                        .distinct()
                        .toList());
        if (this.specialties != null && this.specialties.isBlank()) {
            this.specialties = null;
        }
    }

    public boolean hasCoordinates() {
        return latitude != null && longitude != null;
    }
}
