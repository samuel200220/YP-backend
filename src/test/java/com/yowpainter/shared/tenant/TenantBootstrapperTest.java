package com.yowpainter.shared.tenant;

import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TenantBootstrapperTest {

    @Test
    void migrationFailureAbortsApplicationStartup() {
        UUID organizationId = UUID.randomUUID();
        Artist artist = new Artist();
        artist.setOrganizationId(organizationId);

        ArtistRepositoryPort artistRepository = mock(ArtistRepositoryPort.class);
        when(artistRepository.findAllWithValidatedOrganization()).thenReturn(List.of(artist));

        TenantMigrationService tenantMigrationService = mock(TenantMigrationService.class);
        RuntimeException migrationFailure = new RuntimeException("Tenant migration failed");
        doThrow(migrationFailure).when(tenantMigrationService).migrateTenant(organizationId);

        TenantBootstrapper bootstrapper = new TenantBootstrapper(artistRepository, tenantMigrationService);

        ApplicationArguments arguments = new DefaultApplicationArguments(new String[0]);
        IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> bootstrapper.run(arguments));
        assertThat(thrown)
                .hasMessage("Tenant schema bootstrapping failed");
        assertThat(thrown.getCause()).isSameAs(migrationFailure);
        verify(tenantMigrationService).migrateTenant(organizationId);
    }
}
