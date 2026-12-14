package com.yowpainter.modules.knowledge.domain.model;

/** Article trouve en ligne : un extrait et le lien vers la source d'origine. */
public record OnlineReference(String title, String excerpt, String url, String source) {
}
