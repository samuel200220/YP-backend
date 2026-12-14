package com.yowpainter.modules.artist.domain.model;

import org.junit.jupiter.api.Test;

import static com.yowpainter.modules.artist.domain.model.ArtistRegistrationStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class ArtistRegistrationStatusTest {

    @Test
    void sansActivationAutomatiqueUneSynchronisationNeValidePas() {
        assertThat(guardActivation(PENDING_APPROVAL, ACTIVE, false)).isEqualTo(PENDING_APPROVAL);
        assertThat(guardActivation(PENDING_EMAIL, ACTIVE, false)).isEqualTo(PENDING_APPROVAL);
        assertThat(guardActivation(REJECTED, ACTIVE, false)).isEqualTo(REJECTED);
    }

    @Test
    void conserveUnArtisteDejaValideEtLeComportementAutomatique() {
        assertThat(guardActivation(ACTIVE, ACTIVE, false)).isEqualTo(ACTIVE);
        assertThat(guardActivation(PENDING_EMAIL, ACTIVE, true)).isEqualTo(ACTIVE);
        assertThat(guardActivation(PENDING_EMAIL, PENDING_APPROVAL, false)).isEqualTo(PENDING_APPROVAL);
    }
}
