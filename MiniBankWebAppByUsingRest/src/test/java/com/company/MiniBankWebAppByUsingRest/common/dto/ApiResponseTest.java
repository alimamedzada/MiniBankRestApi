package com.company.MiniBankWebAppByUsingRest.common.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ApiResponseTest {

    @Test
    void of_ShouldPopulatePayloadOnly() {
        ApiResponse<String> response = ApiResponse.of("payload");

        assertEquals("payload", response.getObj());
        assertNull(response.getSuccessMessage());
        assertNull(response.getErrorMessage());
        assertEquals(0, response.getErrorCode());
    }

    @Test
    void of_ShouldPopulatePayloadAndSuccessMessage() {
        ApiResponse<Integer> response = ApiResponse.of(42, "Operation succeeded");

        assertEquals(42, response.getObj());
        assertEquals("Operation succeeded", response.getSuccessMessage());
        assertNull(response.getErrorMessage());
        assertEquals(0, response.getErrorCode());
    }

    @Test
    void of_ShouldPopulateErrorDetails() {
        ApiResponse<Void> response = ApiResponse.of(null, 400, "Bad request");

        assertNull(response.getObj());
        assertEquals(400, response.getErrorCode());
        assertEquals("Bad request", response.getErrorMessage());
    }
}
