package com.yowpainter.shared.kernel;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Construit un {@code username} conforme au contrat de validation du Kernel Core
 * ({@code ^[A-Za-z0-9](?:[A-Za-z0-9._-]{1,30}[A-Za-z0-9])$}, longueur 3..32) à partir
 * d'une adresse e-mail.
 */
public final class KernelUsernameUtils {

    public static final Pattern KERNEL_USERNAME_PATTERN =
            Pattern.compile("^[A-Za-z0-9](?:[A-Za-z0-9._-]{1,30}[A-Za-z0-9])$");

    private static final int MAX_LENGTH = 32;
    private static final int HASH_LENGTH = 8;
    private static final int MAX_PREFIX_LENGTH = MAX_LENGTH - 1 - HASH_LENGTH; // 23

    private KernelUsernameUtils() {
    }

    public static String fromEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);

        // Cas nominal : remplacer '@' par '.' si le resultat ne contient que des caracteres autorises
        // et respecte exactement le pattern [3..32].
        String directCandidate = normalized.replace('@', '.');
        if (directCandidate.length() <= MAX_LENGTH
                && KERNEL_USERNAME_PATTERN.matcher(directCandidate).matches()) {
            return directCandidate;
        }

        // Cas long (> 32), trop court (< 3), caracteres speciaux ('+', etc.) ou debut/fin non alphanumerique :
        // on conserve un prefixe lisible issu de la partie locale + hash deterministe de l'email complet.
        int atIdx = normalized.indexOf('@');
        String localPart = atIdx > 0 ? normalized.substring(0, atIdx) : normalized;
        String sanitized = localPart
                .replaceAll("[^a-z0-9._-]", "_")
                .replaceAll("^[^a-z0-9]+", "")
                .replaceAll("[^a-z0-9]+$", "");

        if (sanitized.length() > MAX_PREFIX_LENGTH) {
            sanitized = sanitized.substring(0, MAX_PREFIX_LENGTH).replaceAll("[^a-z0-9]+$", "");
        }
        if (sanitized.isEmpty()) {
            sanitized = "u";
        }

        return sanitized + "_" + shortSha256(normalized);
    }

    private static String shortSha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, HASH_LENGTH);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
