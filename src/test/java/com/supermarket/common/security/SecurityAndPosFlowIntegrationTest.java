package com.supermarket.common.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.category.entity.Category;
import com.supermarket.category.repository.CategoryRepository;
import com.supermarket.common.BaseIntegrationTest;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.entity.Role;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.product.entity.Product;
import com.supermarket.product.entity.UnitOfMeasure;
import com.supermarket.product.repository.ProductRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end tests through the real security filter chain: login, JWT validation,
 * role checks, and the full cashier flow (open session -> sell -> close) over HTTP.
 */
class SecurityAndPosFlowIntegrationTest extends BaseIntegrationTest {

    private static final String PASSWORD = "S3cure-pass!";

    @Autowired private TestRestTemplate rest;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Value("${jwt.secret}")
    private String jwtSecret;

    // --- authentication ---

    @Test
    void login_withValidCredentials_returnsTokenAndRole() throws Exception {
        Employee cashier = createEmployee(Role.CASHIER);

        ResponseEntity<String> response = post("/api/auth/login",
                Map.of("username", cashier.getUsername(), "password", PASSWORD), null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode data = json(response).get("data");
        assertThat(data.get("token").asText()).isNotBlank();
        assertThat(data.get("role").asText()).isEqualTo("CASHIER");
        assertThat(data.get("id").asLong()).isEqualTo(cashier.getId());
        assertThat(response.getBody()).doesNotContain(PASSWORD).doesNotContain("passwordHash");
    }

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        Employee cashier = createEmployee(Role.CASHIER);

        ResponseEntity<String> response = post("/api/auth/login",
                Map.of("username", cashier.getUsername(), "password", "wrong"), null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(json(response).get("success").asBoolean()).isFalse();
    }

    @Test
    void login_withUnknownUser_returns401() {
        ResponseEntity<String> response = post("/api/auth/login",
                Map.of("username", "nobody-" + suffix(), "password", PASSWORD), null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void login_withBlankFields_returns400() throws Exception {
        ResponseEntity<String> response = post("/api/auth/login", Map.of("username", "", "password", ""), null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(json(response).get("data").has("username")).isTrue();
    }

    // --- token validation ---

    @Test
    void protectedEndpoint_withoutToken_returns401JsonBody() throws Exception {
        ResponseEntity<String> response = get("/api/categories", null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(json(response).get("message").asText()).isEqualTo("You are signed out. Sign in to continue");
    }

    @Test
    void protectedEndpoint_withMalformedToken_returns401() {
        assertThat(get("/api/categories", "not.a.jwt").getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void protectedEndpoint_withTokenSignedByAnotherKey_returns401() {
        Employee admin = createEmployee(Role.ADMIN);
        String forged = Jwts.builder()
                .subject(admin.getUsername())
                .claim("role", "ROLE_ADMIN")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(
                        "YW5vdGhlci1rZXktdGhhdC1pcy1sb25nLWVub3VnaC1mb3ItaHMyNTYtc2lnbmluZw==")))
                .compact();

        assertThat(get("/api/categories", forged).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void protectedEndpoint_withExpiredToken_returns401() {
        Employee admin = createEmployee(Role.ADMIN);
        String expired = Jwts.builder()
                .subject(admin.getUsername())
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret)))
                .compact();

        assertThat(get("/api/categories", expired).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void protectedEndpoint_withTokenOfDeletedEmployee_returns401() {
        Employee cashier = createEmployee(Role.CASHIER);
        String token = login(cashier);
        employeeRepository.delete(cashier);

        assertThat(get("/api/categories", token).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void validToken_grantsAccess() {
        String token = login(createEmployee(Role.CASHIER));

        assertThat(get("/api/categories", token).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // --- role-based authorization ---

    @Test
    void cashier_cannotUseAdminEndpoints() {
        String cashierToken = login(createEmployee(Role.CASHIER));

        assertThat(post("/api/categories", Map.of("nameAr", "فئة " + suffix()), cashierToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/employees", cashierToken).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/reports/sales?from=2026-01-01&to=2026-01-31", cashierToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void admin_canUseAdminEndpoints() {
        String adminToken = login(createEmployee(Role.ADMIN));

        assertThat(post("/api/categories", Map.of("nameAr", "فئة " + suffix()), adminToken).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(get("/api/employees", adminToken).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // --- full POS flow ---

    @Test
    void cashierShift_openSellClose_computesExpectedCashAndEnforcesOwnership() throws Exception {
        Employee cashier = createEmployee(Role.CASHIER);
        Employee otherCashier = createEmployee(Role.CASHIER);
        String token = login(cashier);
        String otherToken = login(otherCashier);
        Product product = createProduct(new BigDecimal("12.50"), 10);

        // selling without an open session is rejected
        ResponseEntity<String> noSession = post("/api/sales", saleBody(product.getId(), 1, "CASH", null), token);
        assertThat(noSession.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<String> opened = post("/api/sessions/open", Map.of("openingCash", 100), token);
        assertThat(opened.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long sessionId = json(opened).get("data").get("id").asLong();

        // opening a second session is rejected
        assertThat(post("/api/sessions/open", Map.of("openingCash", 100), token).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        // cash sale: 3 x 12.50 = 37.50, minus 2.50 discount = 35.00
        ResponseEntity<String> cashSale = post("/api/sales", saleBody(product.getId(), 3, "CASH", "2.50"), token);
        assertThat(cashSale.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode sale = json(cashSale).get("data");
        assertThat(sale.get("total").decimalValue()).isEqualByComparingTo("35.00");
        assertThat(sale.get("receiptNumber").asText()).startsWith("REC-");

        // card sale does not count towards the cash drawer
        assertThat(post("/api/sales", saleBody(product.getId(), 1, "CARD", null), token).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);

        // discount above subtotal is rejected
        assertThat(post("/api/sales", saleBody(product.getId(), 1, "CASH", "50.00"), token).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        // insufficient stock is rejected (6 left)
        assertThat(post("/api/sales", saleBody(product.getId(), 7, "CASH", null), token).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(productRepository.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualByComparingTo("6");

        // another cashier cannot close this session
        ResponseEntity<String> hijack = post("/api/sessions/" + sessionId + "/close",
                Map.of("closingCash", 0), otherToken);
        assertThat(hijack.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // owner closes: expected = 100 opening + 35 cash
        ResponseEntity<String> closed = post("/api/sessions/" + sessionId + "/close",
                Map.of("closingCash", 135), token);
        assertThat(closed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(json(closed).get("data").get("expectedClosingCash").decimalValue()).isEqualByComparingTo("135.00");
        assertThat(json(closed).get("data").get("status").asText()).isEqualTo("CLOSED");

        // closed session is immutable and no longer accepts sales
        assertThat(post("/api/sessions/" + sessionId + "/close", Map.of("closingCash", 1), token).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(post("/api/sales", saleBody(product.getId(), 1, "CASH", null), token).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    // --- helpers ---

    private Employee createEmployee(Role role) {
        Employee employee = new Employee();
        employee.setUsername(role.name().toLowerCase() + "-" + suffix());
        employee.setFullName("Security Test " + role);
        employee.setPasswordHash(passwordEncoder.encode(PASSWORD));
        employee.setRole(role);
        return employeeRepository.save(employee);
    }

    private Product createProduct(BigDecimal price, int stock) {
        Category category = new Category();
        category.setNameAr("فئة " + suffix());
        categoryRepository.save(category);

        Product product = new Product();
        product.setSku("SKU-" + suffix());
        product.setNameAr("Product " + suffix());
        product.setSellingPrice(price);
        product.setCostPrice(BigDecimal.ONE);
        product.setStockQuantity(BigDecimal.valueOf(stock));
        product.setMinimumStockLevel(new BigDecimal("0"));
        product.setUnitOfMeasure(UnitOfMeasure.PIECE);
        product.setCategory(category);
        product.setIsActive(true);
        return productRepository.save(product);
    }

    private String login(Employee employee) {
        try {
            ResponseEntity<String> response = post("/api/auth/login",
                    Map.of("username", employee.getUsername(), "password", PASSWORD), null);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            return json(response).get("data").get("token").asText();
        } catch (Exception ex) {
            throw new IllegalStateException("Login failed for " + employee.getUsername(), ex);
        }
    }

    private static Map<String, Object> saleBody(Long productId, int quantity, String paymentMethod, String discount) {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("items", List.of(Map.of("productId", productId, "quantity", quantity)));
        body.put("paymentMethod", paymentMethod);
        if (discount != null) {
            body.put("discount", new BigDecimal(discount));
        }
        return body;
    }

    private ResponseEntity<String> post(String url, Object body, String token) {
        return rest.exchange(url, HttpMethod.POST, new HttpEntity<>(body, headers(token)), String.class);
    }

    private ResponseEntity<String> get(String url, String token) {
        return rest.exchange(url, HttpMethod.GET, new HttpEntity<>(headers(token)), String.class);
    }

    private static HttpHeaders headers(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return headers;
    }

    private JsonNode json(ResponseEntity<String> response) throws Exception {
        return objectMapper.readTree(response.getBody());
    }

    private static String suffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
