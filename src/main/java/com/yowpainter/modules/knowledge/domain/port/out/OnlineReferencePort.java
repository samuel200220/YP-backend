package com.yowpainter.modules.knowledge.domain.port.out;

import com.yowpainter.modules.knowledge.domain.model.OnlineReference;

import java.util.List;

public interface OnlineReferencePort {

    /** @param language code a deux lettres de l'edition a interroger */
    List<OnlineReference> search(String query, String language, int limit);
}
