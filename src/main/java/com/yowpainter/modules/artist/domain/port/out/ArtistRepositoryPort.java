package com.yowpainter.modules.artist.domain.port.out;

import com.yowpainter.modules.artist.domain.model.Artist;
import java.util.UUID;

public interface ArtistRepositoryPort {

    java.util.Optional<Artist> findBySlug(String slug);
    java.util.Optional<Artist> findById(UUID id);

    /** Les ecrans designent un artiste par son slug ou, a defaut, par son identifiant. */
    static java.util.Optional<Artist> findBySlugOrId(ArtistRepositoryPort repository, String reference) {
        java.util.Optional<Artist> artist = repository.findBySlug(reference);
        if (artist.isPresent() || reference == null || !reference.matches("[0-9a-fA-F-]{36}")) {
            return artist;
        }
        return repository.findById(UUID.fromString(reference));
    }
    java.util.Optional<Artist> findByEmail(String email);
    java.util.Optional<Artist> findByKernelUserId(UUID kernelUserId);
    java.util.Optional<Artist> findByKernelActorId(UUID kernelActorId);
    java.util.Optional<Artist> findByOrganizationId(UUID organizationId);
    java.util.List<Artist> findByStatus(String status);
    java.util.List<Artist> findByStatusIn(java.util.Collection<String> statuses);
    java.util.List<Artist> findAllWithValidatedOrganization();
    java.util.List<Artist> findAll();
    Artist save(Artist artist);
    long count();
}
