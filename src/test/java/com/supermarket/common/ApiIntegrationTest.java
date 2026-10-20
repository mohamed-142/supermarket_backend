package com.supermarket.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.entity.Role;
import com.supermarket.employee.repository.EmployeeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base for HTTP-level integration tests: talks to the running application through its public
 * REST API only, so tests keep describing behaviour while the internals change.
 */
public abstract class ApiIntegrationTest extends BaseIntegrationTest {

    private static final String PASSWORD = "S3cure-pass!";
    private static final java.util.concurrent.atomic.AtomicInteger NUMERIC_SKUS =
            new java.util.concurrent.atomic.AtomicInteger(10000);
    private static final java.util.concurrent.atomic.AtomicInteger MOBILES =
            new java.util.concurrent.atomic.AtomicInteger((int) (System.currentTimeMillis() % 100_000_000));

    @Autowired protected TestRestTemplate rest;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    // --- actors ---

    protected String adminToken() {
        return login(createEmployee(Role.ADMIN));
    }

    /** A cashier with an open session, ready to sell. */
    protected String cashierWithOpenSession() {
        String token = login(createEmployee(Role.CASHIER));
        assertThat(post("/api/sessions/open", Map.of("openingCash", 100), token).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        return token;
    }

    // --- catalogue ---

    protected long createCategory(String adminToken) {
        String suffix = suffix();
        ResponseEntity<String> response = post("/api/categories",
                Map.of("nameAr", "فئة " + suffix, "nameEn", "cat-" + suffix), adminToken);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return data(response).get("id").asLong();
    }

    /** Request body for {@code POST /api/products}; callers tweak fields before posting. */
    protected Map<String, Object> productBody(long categoryId, String sku, String unit, String price, String stock) {
        Map<String, Object> body = new HashMap<>();
        body.put("sku", sku);
        body.put("nameAr", "منتج " + sku);
        body.put("nameEn", "Product " + sku);
        body.put("sellingPrice", price);
        body.put("costPrice", "1.00");
        body.put("stockQuantity", stock);
        body.put("minimumStockLevel", "0");
        body.put("unitOfMeasure", unit);
        body.put("categoryId", categoryId);
        return body;
    }

    protected long createProduct(String adminToken, Map<String, Object> body) {
        ResponseEntity<String> response = post("/api/products", body, adminToken);
        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.CREATED);
        return data(response).get("id").asLong();
    }

    protected JsonNode getProduct(long productId, String token) {
        ResponseEntity<String> response = get("/api/products/" + productId, token);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return data(response);
    }

    // --- suppliers ---

    protected long createSupplier(String adminToken) {
        String suffix = suffix();
        ResponseEntity<String> response = post("/api/suppliers",
                Map.of("nameAr", "مورد " + suffix, "nameEn", "Supplier " + suffix), adminToken);
        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.CREATED);
        return data(response).get("id").asLong();
    }

    /** The built-in "New external supplier", used when the real supplier is not saved yet. */
    protected JsonNode externalSupplier(String adminToken) {
        JsonNode found = data(get("/api/suppliers?search=New external supplier", adminToken)).get("items");
        for (JsonNode supplier : found) {
            if (supplier.get("isPlaceholder").asBoolean()) {
                return supplier;
            }
        }
        throw new AssertionError("No built-in external supplier in " + found);
    }

    /** Unique within the shared test database: 01 + 9 digits. */
    protected static String uniqueMobile() {
        return "01" + String.format("%09d", MOBILES.getAndIncrement());
    }

    // --- deliveries ---

    protected static Map<String, Object> deliveryBody(Long supplierId, String note, String invoice,
                                                      List<Map<String, Object>> lines) {
        Map<String, Object> body = new HashMap<>();
        body.put("supplierId", supplierId);
        body.put("supplierNote", note);
        body.put("invoiceNumber", invoice);
        body.put("lines", lines);
        return body;
    }

    /** Any field may be null, to test what the server says about it. */
    protected static Map<String, Object> deliveryLine(Long productId, String quantity, String unitCost) {
        Map<String, Object> line = new HashMap<>();
        line.put("productId", productId);
        line.put("quantity", quantity);
        line.put("unitCost", unitCost);
        return line;
    }

    /** {@code POST /api/deliveries} as the Deliveries screen sends it: the delivery as JSON plus invoice photos. */
    protected ResponseEntity<String> receiveDelivery(String token, Map<String, Object> delivery, String language,
                                                     byte[]... photos) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);
        form.add("delivery", new HttpEntity<>(delivery, json));
        for (int i = 0; i < photos.length; i++) {
            form.add("photos", file("invoice-" + (i + 1) + ".jpg", photos[i]));
        }
        return multipart(HttpMethod.POST, "/api/deliveries", form, token, language);
    }

    /** Receives one line from a new supplier and returns the delivery. */
    protected JsonNode receive(String adminToken, long productId, String quantity, String unitCost) {
        ResponseEntity<String> response = receiveDelivery(adminToken, deliveryBody(createSupplier(adminToken), null, null,
                List.of(deliveryLine(productId, quantity, unitCost))), null);
        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.CREATED);
        return data(response);
    }

    // --- sales ---

    protected static Map<String, Object> line(long productId, String quantity) {
        return Map.of("productId", productId, "quantity", new java.math.BigDecimal(quantity));
    }

    protected static Map<String, Object> saleBody(List<Map<String, Object>> lines) {
        Map<String, Object> body = new HashMap<>();
        body.put("items", lines);
        body.put("paymentMethod", "CASH");
        return body;
    }

    // --- HTTP ---

    protected ResponseEntity<String> post(String url, Object body, String token) {
        return post(url, body, token, null);
    }

    /** POST as a screen in {@code language} ("ar" / "en"), sent the way the frontend does: Accept-Language. */
    protected ResponseEntity<String> post(String url, Object body, String token, String language) {
        return rest.exchange(url, HttpMethod.POST, new HttpEntity<>(body, headers(token, language)), String.class);
    }

    protected ResponseEntity<String> put(String url, Object body, String token) {
        return rest.exchange(url, HttpMethod.PUT, new HttpEntity<>(body, headers(token)), String.class);
    }

    protected ResponseEntity<String> delete(String url, String token) {
        return delete(url, token, null);
    }

    protected ResponseEntity<String> delete(String url, String token, String language) {
        return rest.exchange(url, HttpMethod.DELETE, new HttpEntity<>(headers(token, language)), String.class);
    }

    protected ResponseEntity<String> get(String url, String token) {
        return get(url, token, null);
    }

    protected ResponseEntity<String> get(String url, String token, String language) {
        return rest.exchange(url, HttpMethod.GET, new HttpEntity<>(headers(token, language)), String.class);
    }

    /** A multipart form with one file, as a browser sends it. */
    protected ResponseEntity<String> upload(HttpMethod method, String url, String part, String fileName, byte[] content,
                                            String token, String language) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add(part, file(fileName, content));
        return multipart(method, url, form, token, language);
    }

    protected ResponseEntity<String> multipart(HttpMethod method, String url, MultiValueMap<String, Object> form,
                                               String token, String language) {
        HttpHeaders headers = headers(token, language);
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return rest.exchange(url, method, new HttpEntity<>(form, headers), String.class);
    }

    /** A file part; its declared type says nothing, so only the content can tell what it is. */
    protected static HttpEntity<ByteArrayResource> file(String fileName, byte[] content) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        return new HttpEntity<>(new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return fileName;
            }
        }, headers);
    }

    protected ResponseEntity<byte[]> download(String url, String token) {
        HttpHeaders headers = headers(token, null);
        headers.setAccept(List.of(MediaType.ALL));
        return rest.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), byte[].class);
    }

    protected JsonNode data(ResponseEntity<String> response) {
        try {
            return objectMapper.readTree(response.getBody()).get("data");
        } catch (Exception ex) {
            throw new IllegalStateException("Response is not JSON: " + response.getBody(), ex);
        }
    }

    /**
     * Weighed products use the scale item code as SKU: all digits, 5 long by default.
     * Sequential so SKUs never collide within the shared test database.
     */
    protected static String numericSku() {
        return String.valueOf(NUMERIC_SKUS.getAndIncrement());
    }

    /** The human-readable {@code message} of an API response. */
    protected String message(ResponseEntity<String> response) {
        try {
            return objectMapper.readTree(response.getBody()).get("message").asText();
        } catch (Exception ex) {
            throw new IllegalStateException("Response has no message: " + response.getBody(), ex);
        }
    }

    protected static String suffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private Employee createEmployee(Role role) {
        Employee employee = new Employee();
        employee.setUsername(role.name().toLowerCase() + "-" + suffix());
        employee.setFullName("Api Test " + role);
        employee.setPasswordHash(passwordEncoder.encode(PASSWORD));
        employee.setRole(role);
        return employeeRepository.save(employee);
    }

    private String login(Employee employee) {
        ResponseEntity<String> response = post("/api/auth/login",
                Map.of("username", employee.getUsername(), "password", PASSWORD), null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return data(response).get("token").asText();
    }

    private static HttpHeaders headers(String token) {
        return headers(token, null);
    }

    private static HttpHeaders headers(String token, String language) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        if (language != null) {
            headers.set(HttpHeaders.ACCEPT_LANGUAGE, language);
        }
        return headers;
    }
}
