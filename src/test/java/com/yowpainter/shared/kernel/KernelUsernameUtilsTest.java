package com.yowpainter.shared.kernel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class KernelUsernameUtilsTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "seanftagat@gmail.com",
            "Alice.Smith@Example.COM",
            "a@b.c",
            "very.long.artist.email.address@organization.example.com",
            "user+tag@gmail.com",
            "._@a.b",
            "x_@domain.org",
            "123@456.789"
    })
    void fromEmail_alwaysMatchesKernelUsernamePattern(String email) {
        String username = KernelUsernameUtils.fromEmail(email);

        assertThat(username)
                .isNotNull()
                .hasSizeBetween(3, 32)
                .matches(KernelUsernameUtils.KERNEL_USERNAME_PATTERN);
    }

    @Test
    void fromEmail_standardShortEmail_replacesAtWithDot() {
        assertThat(KernelUsernameUtils.fromEmail("seanftagat@gmail.com"))
                .isEqualTo("seanftagat.gmail.com");
    }

    @Test
    void fromEmail_plusTagAndUnderscoreDoNotCollide() {
        String withPlus = KernelUsernameUtils.fromEmail("user+tag@gmail.com");
        String withUnderscore = KernelUsernameUtils.fromEmail("user_tag@gmail.com");

        assertThat(withPlus).isNotEqualTo(withUnderscore);
    }

    @Test
    void fromEmail_longEmailsWithSamePrefixDoNotCollide() {
        String email1 = "very.long.artist.email.address.one@example.com";
        String email2 = "very.long.artist.email.address.two@example.com";

        assertThat(KernelUsernameUtils.fromEmail(email1))
                .isNotEqualTo(KernelUsernameUtils.fromEmail(email2));
    }

    @Test
    void fromEmail_nullOrBlank_returnsNull() {
        assertThat(KernelUsernameUtils.fromEmail(null)).isNull();
        assertThat(KernelUsernameUtils.fromEmail("   ")).isNull();
    }
}
