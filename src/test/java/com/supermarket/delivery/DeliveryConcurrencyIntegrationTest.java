package com.supermarket.delivery;

import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** G2.5: deliveries saved while the tills sell the same product never lose stock or share a number. */
class DeliveryConcurrencyIntegrationTest extends ApiIntegrationTest {

    private static final int DELIVERIES = 5;
    private static final int SALES = 5;

    @Test
    void deliveriesAndSalesAtTheSameMoment_leaveTheStockRight() throws Exception {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));
        long supplierId = createSupplier(admin);
        List<String> cashiers = new ArrayList<>();
        for (int i = 0; i < SALES; i++) {
            cashiers.add(cashierWithOpenSession());
        }

        List<Callable<ResponseEntity<String>>> requests = new ArrayList<>();
        for (int i = 0; i < DELIVERIES; i++) {
            requests.add(() -> receiveDelivery(admin, deliveryBody(supplierId, null, null,
                    List.of(deliveryLine(tea, "4", "2.00"))), null));
        }
        for (String cashier : cashiers) {
            requests.add(() -> post("/api/sales", saleBody(List.of(line(tea, "2"))), cashier));
        }
        List<HttpStatus> statuses = runTogether(requests).stream()
                .map(response -> HttpStatus.valueOf(response.getStatusCode().value())).toList();

        assertThat(statuses).containsOnly(HttpStatus.CREATED);
        // 10 + 5 x 4 delivered - 5 x 2 sold
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("20");
        assertThat(data(get("/api/stock-movements?productId=" + tea, admin)).get("items").get(0)
                .get("stockAfter").decimalValue()).isEqualByComparingTo("20");
    }

    @Test
    void deliveriesSavedAtTheSameMoment_getDifferentNumbers() throws Exception {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long supplierId = createSupplier(admin);
        List<Callable<ResponseEntity<String>>> requests = new ArrayList<>();
        for (int i = 0; i < DELIVERIES; i++) {
            // a different product each, so nothing but the numbering makes them wait for one another
            long product = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "0"));
            requests.add(() -> receiveDelivery(admin, deliveryBody(supplierId, null, null,
                    List.of(deliveryLine(product, "1", "1.00"))), null));
        }

        List<ResponseEntity<String>> responses = runTogether(requests);

        assertThat(responses).allSatisfy(response ->
                assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.CREATED));
        assertThat(responses.stream().map(response -> data(response).get("deliveryNumber").asText()))
                .doesNotHaveDuplicates().hasSize(DELIVERIES);
    }

    private static List<ResponseEntity<String>> runTogether(List<Callable<ResponseEntity<String>>> requests)
            throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(requests.size());
        List<Future<ResponseEntity<String>>> futures = new ArrayList<>();
        for (Callable<ResponseEntity<String>> request : requests) {
            futures.add(pool.submit(() -> {
                start.await();
                return request.call();
            }));
        }
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(60, TimeUnit.SECONDS)).isTrue();
        List<ResponseEntity<String>> responses = new ArrayList<>();
        for (Future<ResponseEntity<String>> future : futures) {
            responses.add(future.get());
        }
        return responses;
    }
}
