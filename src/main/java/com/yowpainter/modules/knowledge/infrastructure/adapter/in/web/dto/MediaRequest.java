package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeMediaType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Media rattache a une fiche. L'URL provient d'un upload prealable
 * (POST /api/me/files/upload : JPG, PNG, WebP ou MP4).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MediaRequest {

    @NotBlank(message = "L'URL du media est obligatoire")
    @Size(max = 1000)
    private String url;

    @NotNull(message = "Le type de media est obligatoire")
    private KnowledgeMediaType mediaType;

    @Size(max = 255)
    private String caption;
}
