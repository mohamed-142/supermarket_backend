package com.supermarket.common.exception;

import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Error responses must tell the user what is wrong, concisely, in the {@code message} the screens display.
 */
class ApiErrorMessagesIntegrationTest extends ApiIntegrationTest {

    @Test
    void missingField_isNamedInTheMessage_notAGenericValidationFailed() {
        String admin = adminToken();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10");
        body.remove("costPrice");

        ResponseEntity<String> response = post("/api/products", body, admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("Cost price is required");
        assertThat(data(response).get("costPrice").asText()).isEqualTo("Cost price is required");
    }

    @Test
    void severalInvalidFields_areAllListedInTheMessage() {
        String admin = adminToken();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10");
        body.remove("costPrice");
        body.remove("sellingPrice");

        ResponseEntity<String> response = post("/api/products", body, admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).contains("Cost price is required").contains("Selling price is required");
    }

    @Test
    void productWithoutACategory_isToldToChooseOne() {
        String admin = adminToken();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10");
        body.put("categoryId", 0); // what the form sent when no category was picked

        ResponseEntity<String> response = post("/api/products", body, admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("Category is required");
    }
}
