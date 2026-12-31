package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.knowledge.domain.model.ContentStatus;
import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.domain.port.out.KnowledgeSheetRepositoryPort;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PainterMapPoint;
import com.yowpainter.shared.utils.UrlSanitizer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Carte interactive des peintres : artistes valides qui ont renseigne leurs coordonnees,
 * filtrables par nom ou specialite.
 */
@Service
@RequiredArgsConstructor
public class KnowledgePainterMapService {

    private final ArtistRepositoryPort artistRepository;
    private final KnowledgeSheetRepositoryPort sheetRepository;

    /**
     * @param query     filtre texte sur le nom, le slug ou la ville (facultatif)
     * @param specialty filtre exact (insensible a la casse) sur une specialite (facultatif)
     */
    @Transactional(readOnly = true)
    public List<PainterMapPoint> listPainters(String query, String specialty) {
        String needle = query == null || query.isBlank() ? null : query.trim().toLowerCase();
        String wantedSpecialty = specialty == null || specialty.isBlank() ? null : specialty.trim();
        Map<UUID, Long> publishedByAuthor = sheetRepository.findByStatus(ContentStatus.PUBLISHED).stream()
                .collect(Collectors.groupingBy(KnowledgeSheet::getAuthorId, Collectors.counting()));

        return artistRepository.findAll().stream()
                .filter(artist -> ArtistRegistrationStatus.ACTIVE.equalsIgnoreCase(artist.getStatus()))
                .filter(Artist::hasCoordinates)
                .filter(artist -> needle == null || matches(artist, needle))
                .filter(artist -> wantedSpecialty == null || artist.getSpecialtyList().stream()
                        .anyMatch(s -> s.equalsIgnoreCase(wantedSpecialty)))
                .map(artist -> PainterMapPoint.builder()
                        .id(artist.getId())
                        .slug(artist.getSlug())
                        .name(artist.getArtistName())
                        .avatarUrl(UrlSanitizer.sanitizeFileUrl(artist.getProfilePictureUrl()))
                        .location(artist.getLocation())
                        .specialties(artist.getSpecialtyList())
                        .latitude(artist.getLatitude())
                        .longitude(artist.getLongitude())
                        .publishedSheets(publishedByAuthor.getOrDefault(artist.getId(), 0L))
                        .build())
                .sorted(Comparator.comparing(PainterMapPoint::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Specialites declarees par les artistes valides, dedoublonnees (casse ignoree) et triees. */
    @Transactional(readOnly = true)
    public List<String> listSpecialties() {
        Map<String, String> byLowerCase = new TreeMap<>();
        artistRepository.findAll().stream()
                .filter(artist -> ArtistRegistrationStatus.ACTIVE.equalsIgnoreCase(artist.getStatus()))
                .flatMap(artist -> artist.getSpecialtyList().stream())
                .forEach(s -> byLowerCase.putIfAbsent(s.toLowerCase(), s));
        return List.copyOf(byLowerCase.values());
    }

    private static boolean matches(Artist artist, String needle) {
        return contains(artist.getArtistName(), needle)
                || contains(artist.getSlug(), needle)
                || contains(artist.getLocation(), needle);
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase().contains(needle);
    }
}
