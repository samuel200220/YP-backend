package com.yowpainter.modules.admin.infrastructure.adapter.in.web;

import com.yowpainter.modules.admin.application.service.AdminService;
import com.yowpainter.modules.admin.application.service.AdminGovernanceService;
import com.yowpainter.modules.admin.application.service.AuditLogService;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.AuditLogResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.BusinessActorGovernanceResponse;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.OrganizationGovernanceResponse;
import com.yowpainter.modules.knowledge.infrastructure.adapter.in.web.dto.PageResponse;
import com.yowpainter.modules.admin.application.service.ArtistApprovalService;
import com.yowpainter.modules.admin.infrastructure.adapter.in.web.dto.ArtistApprovalResponse;
import com.yowpainter.modules.artist.domain.port.out.ArtistRepositoryPort;
import com.yowpainter.modules.auth.domain.model.AppUser;
import com.yowpainter.modules.auth.domain.model.UserRole;
import com.yowpainter.modules.auth.domain.port.out.AppUserRepositoryPort;
import com.yowpainter.modules.artist.domain.model.Artist;
import com.yowpainter.shared.kernel.KernelBootstrapAdminSession;
import com.yowpainter.shared.kernel.adapter.dto.KernelChainValidationReportDto;
import com.yowpainter.shared.kernel.port.KernelWalletPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminAndBlockchainControllerHttpTest {

    private static final UUID ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired MockMvc mockMvc;
    @MockitoBean AdminService adminService;
    @MockitoBean AdminGovernanceService adminGovernanceService;
    @MockitoBean AuditLogService auditLogService;
    @MockitoBean ArtistApprovalService artistApprovalService;
    @MockitoBean ArtistRepositoryPort artistRepository;
    @MockitoBean AppUserRepositoryPort userRepository;
    @MockitoBean KernelWalletPort kernelWalletPort;
    @MockitoBean KernelBootstrapAdminSession bootstrapAdminSession;

    @BeforeEach
    void setUpSecurityUsers() {
        AppUser admin = AppUser.builder().id(ID).email("admin@example.test").passwordHash("unused")
                .role(UserRole.ROLE_ADMIN).build();
        Artist artist = Artist.builder().id(UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"))
                .email("artist@example.test").passwordHash("unused").role(UserRole.ROLE_ARTIST)
                .artistName("Artist").slug("artist").build();
        when(userRepository.findByEmail("admin@example.test")).thenReturn(Optional.of(admin));
        when(artistRepository.findByEmail("artist@example.test")).thenReturn(Optional.of(artist));
    }

    @Test
    void adminEndpointsReturnDataAndMapServiceOutcomes() throws Exception {
        BusinessActorGovernanceResponse businessActor = BusinessActorGovernanceResponse.builder()
                .businessActorId(ID).name("Artist").governanceStatus("PENDING_REVIEW").build();
        BusinessActorGovernanceResponse rejectedBusinessActor = BusinessActorGovernanceResponse.builder()
                .businessActorId(ID).name("Artist").governanceStatus("REJECTED").build();
        OrganizationGovernanceResponse organization = OrganizationGovernanceResponse.builder()
                .organizationId(ID).shortName("Atelier").status("PENDING_REVIEW").build();
        OrganizationGovernanceResponse rejectedOrganization = OrganizationGovernanceResponse.builder()
                .organizationId(ID).shortName("Atelier").status("REJECTED").build();

        when(artistApprovalService.listPendingArtists()).thenReturn(List.of());
        when(adminGovernanceService.listBusinessActors(null)).thenReturn(List.of(businessActor));
        when(adminGovernanceService.approveBusinessActor(ID, null)).thenReturn(businessActor);
        when(adminGovernanceService.rejectBusinessActor(ID, "incomplete")).thenReturn(rejectedBusinessActor);
        when(adminGovernanceService.listOrganizations(null)).thenReturn(List.of(organization));
        when(adminGovernanceService.approveOrganization(ID, null)).thenReturn(organization);
        when(adminGovernanceService.rejectOrganization(ID, "incomplete")).thenReturn(rejectedOrganization);
        when(artistApprovalService.rejectArtist(eq(ID), any())).thenReturn(
                ArtistApprovalResponse.builder().status("REJECTED").email("artist@example.test").build());
        when(adminService.getAllTenants()).thenReturn(List.of());
        when(adminService.getAllUsers()).thenReturn(List.of());
        when(adminService.getGlobalStats()).thenReturn(Map.of("total_users", 3, "total_tenants", 1));

        mockMvc.perform(get("/api/admin/artists/pending").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mockMvc.perform(get("/api/admin/business-actors").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].businessActorId").value(ID.toString()));
        mockMvc.perform(post("/api/admin/business-actors/" + ID + "/approve").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.governanceStatus").value("PENDING_REVIEW"));
        mockMvc.perform(post("/api/admin/business-actors/" + ID + "/reject").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"incomplete\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.governanceStatus").value("REJECTED"));
        mockMvc.perform(get("/api/admin/organizations").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].organizationId").value(ID.toString()));
        mockMvc.perform(post("/api/admin/organizations/" + ID + "/approve").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING_REVIEW"));
        mockMvc.perform(post("/api/admin/organizations/" + ID + "/reject").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"incomplete\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        mockMvc.perform(post("/api/admin/artists/" + ID + "/reject").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"incomplete\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        mockMvc.perform(get("/api/admin/tenants").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mockMvc.perform(patch("/api/admin/tenants/" + ID + "/status").param("status", "SUSPENDED").with(admin()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/users").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mockMvc.perform(delete("/api/admin/artists/" + ID).with(admin())).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/admin/users/" + ID).with(admin())).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/admin/stats").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total_users").value(3));
        when(auditLogService.search("KNOWLEDGE_SHEET_APPROVED", null, 0, 50)).thenReturn(
                PageResponse.<AuditLogResponse>builder()
                        .content(List.of(AuditLogResponse.builder().action("KNOWLEDGE_SHEET_APPROVED")
                                .actorEmail("admin@example.test").build()))
                        .page(0).size(50).totalElements(1).totalPages(1).build());
        mockMvc.perform(get("/api/admin/logs").param("action", "KNOWLEDGE_SHEET_APPROVED").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].action").value("KNOWLEDGE_SHEET_APPROVED"))
                .andExpect(jsonPath("$.content[0].actorEmail").value("admin@example.test"))
                .andExpect(jsonPath("$.totalElements").value(1));

        // Les actions d'administration sont tracees dans le journal d'audit.
        verify(adminGovernanceService).approveBusinessActor(ID, null);
        verify(adminGovernanceService).rejectBusinessActor(ID, "incomplete");
        verify(adminGovernanceService).approveOrganization(ID, null);
        verify(adminGovernanceService).rejectOrganization(ID, "incomplete");
        verify(adminService).deleteArtist(ID);
        verify(auditLogService).record(any(), eq("ARTIST_REJECTED"), eq("ARTIST"), eq(ID), isNull());
        verify(auditLogService).record(any(), eq("ARTIST_DELETED"), eq("ARTIST"), eq(ID), isNull());
        verify(auditLogService).record(any(), eq("TENANT_STATUS_CHANGED"), eq("ARTIST"), eq(ID), eq("SUSPENDED"));
        verify(auditLogService).record(any(), eq("USER_DELETED"), eq("USER"), eq(ID), isNull());
        mockMvc.perform(get("/api/admin/me").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@example.test"))
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"));

        doThrow(new IllegalArgumentException("missing"))
                .when(adminService).updateTenantStatus(ID, "UNKNOWN");
        mockMvc.perform(patch("/api/admin/tenants/" + ID + "/status").param("status", "UNKNOWN").with(admin()))
                .andExpect(status().isNotFound());
        doThrow(new IllegalArgumentException("missing")).when(adminService).deleteUser(ID);
        mockMvc.perform(delete("/api/admin/users/" + ID).with(admin())).andExpect(status().isNotFound());
    }

    @Test
    void adminBlockchainEndpointsUseBootstrapCredentialsAndRequireAdminRole() throws Exception {
        when(bootstrapAdminSession.getBootstrapAdminAccessToken()).thenReturn("bootstrap-token");
        when(kernelWalletPort.listTransactions(ID, "COMOPS_MAIN", "bootstrap-token")).thenReturn(List.of());
        when(kernelWalletPort.validateChain(ID, "CUSTOM", "bootstrap-token")).thenReturn(
                new KernelChainValidationReportDto("CUSTOM", true, 4, 9L, "hash", List.of()));

        mockMvc.perform(get("/api/admin/blockchain/transactions").param("organizationId", ID.toString()).with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mockMvc.perform(get("/api/admin/blockchain/validate").param("organizationId", ID.toString())
                        .param("chainCode", "CUSTOM").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.valid").value(true));
        mockMvc.perform(get("/api/admin/blockchain/transactions")
                        .header("Authorization", "Bearer test-token-artist@example.test")
                        .param("organizationId", ID.toString()))
                .andExpect(status().isForbidden());
    }

    private RequestPostProcessor admin() {
        return request -> {
            request.addHeader("Authorization", "Bearer test-token-admin@example.test");
            return request;
        };
    }
}
