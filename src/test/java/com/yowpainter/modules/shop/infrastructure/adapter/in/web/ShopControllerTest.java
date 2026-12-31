package com.yowpainter.modules.shop.infrastructure.adapter.in.web;

import com.yowpainter.modules.payment.application.service.PaymentInitiationResult;
import com.yowpainter.modules.payment.application.service.PaymentService;
import com.yowpainter.modules.shop.application.service.ShopService;
import com.yowpainter.modules.shop.domain.model.OrderStatus;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.OrderResponse;
import com.yowpainter.modules.shop.infrastructure.adapter.in.web.dto.ProductResponse;
import com.yowpainter.shared.security.AuthenticatedUserResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@ActiveProfiles("test")
class ShopControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private ShopService shopService;
    @MockitoBean private PaymentService paymentService;
    @MockitoBean private AuthenticatedUserResolver userResolver;

    @Test
    void publicCatalogEndpointsAreAnonymousAndReturnProducts() throws Exception {
        ProductResponse product = ProductResponse.builder().name("Blue vase").build();
        when(shopService.getProductsByArtistSlug("atelier")).thenReturn(List.of(product));
        when(shopService.getAllPublicProducts()).thenReturn(List.of(product));

        mockMvc.perform(get("/api/shop/v1/public/atelier/products"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Blue vase"));
        mockMvc.perform(get("/api/shop/v1/public/products"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Blue vase"));
        verify(shopService).getProductsByArtistSlug("atelier");
        verify(shopService).getAllPublicProducts();
    }

    @Test
    @WithMockUser(roles = "ARTIST")
    void artistCanCreateProductAndReadInventoryAndSales() throws Exception {
        when(userResolver.requireEmail(any())).thenReturn("artist@example.com");
        when(shopService.createProduct(eq("artist@example.com"), any())).thenReturn(
                ProductResponse.builder().name("Blue vase").build());
        when(shopService.getInventory("artist@example.com")).thenReturn(List.of());
        when(shopService.getMySales("artist@example.com")).thenReturn(List.of());

        mockMvc.perform(post("/api/shop/products").with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Blue vase\",\"price\":125.50,\"stockQuantity\":3}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Blue vase"));
        mockMvc.perform(get("/api/shop/inventory").with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST")))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/shop/orders/my-sales").with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST")))
                .andExpect(status().isOk());

        verify(shopService).createProduct(eq("artist@example.com"), any());
        verify(shopService).getInventory("artist@example.com");
        verify(shopService).getMySales("artist@example.com");
    }

    @Test
    @WithMockUser(roles = "BUYER")
    void productCreationRequiresArtistAndValidRequest() throws Exception {
        mockMvc.perform(get("/api/shop/inventory")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/shop/products").with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"price\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "BUYER")
    void buyerCanPlaceOrderCheckoutAndReadPurchases() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(userResolver.requireEmail(any())).thenReturn("buyer@example.com");
        when(shopService.placeOrder(eq("buyer@example.com"), eq("atelier"), any()))
                .thenReturn(OrderResponse.builder().id(orderId).status(OrderStatus.PENDING_PAYMENT).build());
        UUID buyerId = UUID.randomUUID();
        when(userResolver.requireUserId(any())).thenReturn(buyerId);
        when(shopService.getOrderById(orderId)).thenReturn(OrderResponse.builder().id(orderId).buyerId(buyerId)
                .status(OrderStatus.PENDING_PAYMENT).totalAmount(new BigDecimal("25.50")).build());
        when(shopService.getArtistSlugForOrder(orderId)).thenReturn("atelier");
        when(paymentService.initiatePayment(eq(orderId), eq("ORDER"), eq(new BigDecimal("25.50")),
                eq("atelier"), eq("buyer@example.com"), anyList(), isNull(), isNull()))
                .thenReturn(new PaymentInitiationResult(UUID.randomUUID(), "kernel-ref", "PENDING", "https://pay.test"));
        when(shopService.getMyPurchases("buyer@example.com")).thenReturn(List.of());

        mockMvc.perform(post("/api/shop/v1/public/atelier/orders").with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"" + UUID.randomUUID() + "\",\"quantity\":1,\"shippingAddress\":\"Yaounde\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(orderId.toString()));
        mockMvc.perform(post("/api/shop/v1/public/atelier/orders").with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":0,\"shippingAddress\":\"\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/shop/orders/" + orderId + "/checkout")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))
                        .param("phoneNumber", "237600000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentReference").value("kernel-ref"))
                .andExpect(jsonPath("$.redirectUrl").value("https://pay.test"));
        mockMvc.perform(post("/api/shop/orders/" + orderId + "/checkout")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/shop/orders/my-purchases")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER")))
                .andExpect(status().isOk());

        verify(paymentService, times(2)).initiatePayment(eq(orderId), eq("ORDER"), eq(new BigDecimal("25.50")),
                eq("atelier"), eq("buyer@example.com"), anyList(), isNull(), isNull());
    }

    @Test
    @WithMockUser(roles = "BUYER")
    void aBuyerCannotPayAnotherBuyersOrder() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(userResolver.requireUserId(any())).thenReturn(UUID.randomUUID());
        when(shopService.getOrderById(orderId)).thenReturn(OrderResponse.builder().id(orderId)
                .buyerId(UUID.randomUUID()).status(OrderStatus.PENDING_PAYMENT).build());

        mockMvc.perform(post("/api/shop/orders/" + orderId + "/checkout")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))
                        .param("phoneNumber", "237600000001"))
                .andExpect(status().is4xxClientError());
        org.mockito.Mockito.verifyNoInteractions(paymentService);
    }

    @Test
    @WithMockUser(roles = "BUYER")
    void orderDetailsAndStatusMappingsDelegateAndValidateParameters() throws Exception {
        UUID id = UUID.randomUUID();
        when(shopService.getOrderById(id)).thenReturn(OrderResponse.builder().id(id).build());
        mockMvc.perform(get("/api/shop/orders/" + id)
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
        mockMvc.perform(get("/api/shop/orders/not-a-uuid")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER"))).andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/shop/orders/" + id + "/status")
                        .with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/shop/orders/" + id + "/status")
                        .with(SecurityMockMvcRequestPostProcessors.user("buyer").roles("BUYER")).param("status", "SHIPPED"))
                .andExpect(status().isForbidden());

        verify(shopService).getOrderById(id);
    }

    @Test
    void privateOrderEndpointsRequireAuthentication() throws Exception {
        UUID id = UUID.randomUUID();
        mockMvc.perform(get("/api/shop/orders/" + id)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/shop/orders/my-purchases")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/shop/orders/" + id + "/checkout").param("phoneNumber", "237600000001"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ARTIST")
    void artistCanUpdateOrderStatus() throws Exception {
        UUID id = UUID.randomUUID();
        mockMvc.perform(patch("/api/shop/orders/" + id + "/status")
                        .with(SecurityMockMvcRequestPostProcessors.user("artist").roles("ARTIST")).param("status", "SHIPPED"))
                .andExpect(status().isOk());
        verify(shopService).updateOrderStatus(id, OrderStatus.SHIPPED);
    }
}
