package com.yowpainter.modules.artist.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Formulaire « Créer mon organisation » dans l'espace actif de l'artiste (BA approuvé).
 * Relayé au kernel via POST /api/organizations.
 */
public record CreateArtistOrganizationRequest(
        @NotBlank(message = "Le nom de l'organisation est requis") String name,
        String longName,
        String code,
        String email
) {
}
