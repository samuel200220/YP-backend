package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class AuthorSummary {
    private UUID id;
    private String name;
    /** Slug du profil artiste public (null si l'auteur n'est pas un artiste). */
    private String slug;
    private String avatarUrl;
}
