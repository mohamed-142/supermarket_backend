package com.supermarket.stock;

import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G2: movements entered at the same moment are applied one after another, so none is lost and stock never
 * goes below zero.
 */
class StockMovementConcurrencyIntegrationTest extends ApiIntegrationTest {

    private static final int CONCURRENT_REMOVALS = 5;

    @Test
    void simultaneousRemovals_areAppliedOneAtATime_andNeverTakeStockBelowZero() throws Exception {
        String admin = adminToken();
        long productId = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));
        Map<String, Object> damage = Map.of("productId", productId, "type", "DAMAGE", "quantity", 3, "reason", "Crushed");

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT_REMOVALS);
        List<Future<HttpStatus>> results = new ArrayList<>();
        for (int i = 0; i < CONCURRENT_REMOVALS; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return HttpStatus.valueOf(post("/api/stock-movements/adjust", damage, admin).getStatusCode().value());
            }));
        }
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();

        List<HttpStatus> statuses = new ArrayList<>();
        for (Future<HttpStatus> result : results) {
            statuses.add(result.get());
        }
        // 10 in stock covers three removals of 3; the other two find only 1 left
        assertThat(statuses).filteredOn(HttpStatus.CREATED::equals).hasSize(3);
        assertThat(statuses).filteredOn(HttpStatus.BAD_REQUEST::equals).hasSize(2);
        assertThat(getProduct(productId, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("1");
    }
}
