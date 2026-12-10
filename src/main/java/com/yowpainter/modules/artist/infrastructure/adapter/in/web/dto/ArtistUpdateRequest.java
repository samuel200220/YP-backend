package com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class ArtistUpdateRequest {
    private String firstName;
    private String lastName;
    @NotBlank
    private String artistName;
    private String bio;
    private String bannerUrl;
    private String location;

    /** Specialites (null = inchangees, liste vide = effacees). */
    @Size(max = 20)
    private List<@Size(max = 60) String> specialties;

    /** Coordonnees de la carte : a fournir ensemble (null = inchangees). */
    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    private Double latitude;

    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    private Double longitude;
}
