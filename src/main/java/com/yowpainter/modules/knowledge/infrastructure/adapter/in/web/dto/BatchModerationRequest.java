package com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class BatchModerationRequest {

    public enum ContentType { SHEET, ROADMAP }

    public enum Action { APPROVE, REJECT }

    @NotNull
    private ContentType type;

    @NotNull
    private Action action;

    @NotEmpty
    @Size(max = 100)
    private List<UUID> ids;

    /** Motif applique a toutes les entrees en cas de rejet. */
    @Size(max = 2000)
    private String reason;
}
