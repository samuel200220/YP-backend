package com.yowpainter.modules.feedback.infrastructure.adapter.in.web.dto;

import lombok.Data;

/**
 * Corps de POST /api/ratings/like.
 * <p>
 * Champ nommé {@code like} (et non {@code isLike}) pour que Jackson/Lombok
 * exposent bien la propriété JSON {@code "like"} (le préfixe {@code is} d'un
 * boolean est retiré par Lombok). Le frontend envoie donc {@code {"like": true}}.
 * </p>
 */
@Data
public class AppLikeRequest {
    /** true = j'aime, false = je n'aime pas. */
    private boolean like = true;
}
