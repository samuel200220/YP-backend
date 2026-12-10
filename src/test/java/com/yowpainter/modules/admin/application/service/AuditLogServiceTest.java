package com.yowpainter.modules.admin.application.service;

import com.yowpainter.modules.admin.domain.model.AuditLog;
import com.yowpainter.modules.admin.domain.port.out.AuditLogRepositoryPort;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.AuditLogResponse;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock private AuditLogRepositoryPort repository;
    @InjectMocks private AuditLogService service;

    @Test
    void recordStoresActorActionAndTarget() {
        AppUser admin = AppUser.builder().id(UUID.randomUUID()).email("admin@example.test").build();
        UUID target = UUID.randomUUID();

        service.record(admin, "KNOWLEDGE_SHEET_APPROVED", "KNOWLEDGE_SHEET", target, "Glacis");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getActorId()).isEqualTo(admin.getId());
        assertThat(captor.getValue().getActorEmail()).isEqualTo("admin@example.test");
        assertThat(captor.getValue().getAction()).isEqualTo("KNOWLEDGE_SHEET_APPROVED");
        assertThat(captor.getValue().getTargetId()).isEqualTo(target);
        assertThat(captor.getValue().getDetails()).isEqualTo("Glacis");
    }

    @Test
    void aFailingAuditWriteNeverBreaksTheAuditedAction() {
        when(repository.save(any())).thenThrow(new IllegalStateException("db down"));

        assertThatCode(() -> service.record(null, "X", "Y", UUID.randomUUID(), null)).doesNotThrowAnyException();
    }

    @Test
    void searchNormalizesFiltersAndCapsThePageSize() {
        AuditLog entry = AuditLog.builder().id(UUID.randomUUID()).action("USER_DELETED").targetType("USER")
                .actorEmail("admin@example.test").createdAt(LocalDateTime.now()).build();
        when(repository.search(any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(entry), PageRequest.of(0, 100), 1));

        PageResponse<AuditLogResponse> page = service.search("  ", "USER", -3, 5000);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).search(org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.eq("USER"), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
        assertThat(page.getContent()).extracting(AuditLogResponse::getAction).containsExactly("USER_DELETED");
        assertThat(page.getTotalElements()).isEqualTo(1);
    }
}
