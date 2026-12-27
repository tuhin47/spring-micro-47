package me.tuhin47.productservice.controller;

import jakarta.servlet.http.HttpServletRequest;
import me.tuhin47.productservice.payload.request.ProductRequest;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ProductControllerAccessTest {

    @Test
    void catalogReadsRequireCustomerRole() throws NoSuchMethodException {
        assertRole("getProductById", "ROLE_USER", String.class);
        assertRole("getAllProductBySearch", "ROLE_USER", List.class, HttpServletRequest.class);
        assertRole("getProductPrices", "ROLE_USER", String[].class);
    }

    @Test
    void productWritesRequireAdministratorRole() throws NoSuchMethodException {
        assertRole("addProduct", "ROLE_ADMIN", ProductRequest.class);
        assertRole("reduceQuantity", "ROLE_ADMIN", String.class, long.class);
        assertRole("deleteProductById", "ROLE_ADMIN", String.class);
    }

    private void assertRole(String methodName, String role, Class<?>... parameterTypes) throws NoSuchMethodException {
        PreAuthorize annotation = ProductController.class.getMethod(methodName, parameterTypes)
            .getAnnotation(PreAuthorize.class);

        assertNotNull(annotation);
        assertEquals("hasAuthority(T(me.tuhin47.utils.RoleUtils)." + role + ")", annotation.value());
    }
}