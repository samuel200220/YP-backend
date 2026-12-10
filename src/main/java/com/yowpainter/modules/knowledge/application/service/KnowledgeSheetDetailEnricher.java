package com.yowpainter.modules.knowledge.application.service;

import com.yowpainter.modules.knowledge.domain.model.KnowledgeSheet;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.SheetResponse;

/**
 * Point d'extension permettant a d'autres services du module (roadmaps...) d'enrichir
 * la vue detail d'une fiche sans creer de dependance circulaire.
 */
public interface KnowledgeSheetDetailEnricher {
    void enrich(KnowledgeSheet sheet, SheetResponse response, boolean publicView);
}
