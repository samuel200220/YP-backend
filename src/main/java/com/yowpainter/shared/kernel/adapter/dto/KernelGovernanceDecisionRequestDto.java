package com.yowpainter.shared.kernel.adapter.dto;

/**
 * Corps des POST de gouvernance kernel :
 * {@code /api/administration/governance/business-actors/{id}} et {@code .../organizations/{id}}.
 * {@code action} vaut {@code APPROVE} ou {@code REJECT}.
 */
public record KernelGovernanceDecisionRequestDto(String action, String reason) {
}
