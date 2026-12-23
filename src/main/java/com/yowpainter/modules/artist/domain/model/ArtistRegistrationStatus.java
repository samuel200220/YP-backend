package com.yowpainter.modules.artist.domain.model;

import java.util.List;
import java.util.Locale;

/**
 * États du parcours de provisioning d'un artiste, alignés sur le nouveau pipeline KSM
 * (« Guide KSM / interface web ») :
 *
 * <pre>
 *   PENDING_EMAIL        -> compte créé, e-mail non vérifié
 *   EMAIL_VERIFIED       -> e-mail vérifié, peut soumettre son profil Business Actor
 *   BA_PENDING_APPROVAL  -> profil Business Actor soumis, en attente de validation admin (kernel: PENDING_REVIEW)
 *   BA_APPROVED          -> Business Actor approuvé ; l'espace (tenant dédié) est disponible, peut créer son organisation
 *   ORG_PENDING_APPROVAL -> organisation créée dans l'espace, en attente de validation admin
 *   ACTIVE               -> organisation approuvée : l'espace est actif
 *   REJECTED             -> Business Actor ou organisation rejeté(e) par l'admin
 * </pre>
 *
 * <p>Deux approbations manuelles distinctes remplacent l'ancien auto-provisioning en un coup :
 * l'admin approuve d'abord le Business Actor, puis l'organisation, via la gouvernance kernel
 * ({@code /api/administration/governance/*}).</p>
 */
public final class ArtistRegistrationStatus {

    public static final String PENDING_EMAIL = "PENDING_EMAIL";
    public static final String EMAIL_VERIFIED = "EMAIL_VERIFIED";
    public static final String PENDING_APPROVAL = "PENDING_APPROVAL";
    public static final String BA_PENDING_APPROVAL = "BA_PENDING_APPROVAL";
    public static final String BA_APPROVED = "BA_APPROVED";
    public static final String ORG_PENDING_APPROVAL = "ORG_PENDING_APPROVAL";
    public static final String ACTIVE = "ACTIVE";
    public static final String REJECTED = "REJECTED";

    /** Statuts locaux considérés « en attente d'une action de gouvernance admin ». */
    private static final List<String> PENDING_ADMIN_APPROVAL = List.of(
            BA_PENDING_APPROVAL,
            ORG_PENDING_APPROVAL
    );

    private ArtistRegistrationStatus() {
    }

    public static List<String> pendingAdminApprovalStatuses() {
        return PENDING_ADMIN_APPROVAL;
    }

    public static boolean isPendingAdminApproval(String status) {
        return matches(status, PENDING_ADMIN_APPROVAL);
    }

    public static boolean isActive(String status) {
        return ACTIVE.equalsIgnoreCase(safe(status));
    }

    /** L'e-mail est vérifié : l'artiste peut soumettre son profil Business Actor. */
    public static boolean canSubmitBusinessActor(String status) {
        String s = safe(status);
        return EMAIL_VERIFIED.equalsIgnoreCase(s) || REJECTED.equalsIgnoreCase(s);
    }

    private static boolean matches(String status, List<String> candidates) {
        if (status == null || status.isBlank()) {
            return false;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return candidates.stream().anyMatch(candidate -> candidate.equalsIgnoreCase(normalized));
    }

    private static String safe(String status) {
        return status == null ? "" : status.trim();
    }

    /**
     * Sans activation automatique, seul le super admin fait passer un artiste a {@code ACTIVE} :
     * le rattachement Kernel (organisation + acteur) existe des l'inscription et ne vaut pas validation.
     *
     * @return le statut a enregistrer quand une synchronisation propose {@code candidate}
     */
    public static String guardActivation(String current, String candidate, boolean autoProvision) {
        if (autoProvision || ACTIVE.equalsIgnoreCase(current) || !ACTIVE.equalsIgnoreCase(candidate)) {
            return candidate;
        }
        if (PENDING_EMAIL.equalsIgnoreCase(current)
                || EMAIL_VERIFIED.equalsIgnoreCase(current)
                || BA_PENDING_APPROVAL.equalsIgnoreCase(current)
                || BA_APPROVED.equalsIgnoreCase(current)
                || ORG_PENDING_APPROVAL.equalsIgnoreCase(current)) {
            return current;
        }
        return REJECTED.equalsIgnoreCase(current) ? current : PENDING_APPROVAL;
    }
}
