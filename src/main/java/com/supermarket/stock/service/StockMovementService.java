package com.supermarket.stock.service;

import com.supermarket.common.response.PagedResponse;
import com.supermarket.delivery.entity.Delivery;
import com.supermarket.employee.entity.Employee;
import com.supermarket.product.entity.Product;
import com.supermarket.stock.dto.request.AdjustStockRequest;
import com.supermarket.stock.dto.response.StockMovementResponse;
import com.supermarket.stock.entity.StockMovement;
import com.supermarket.stock.entity.StockMovementType;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;

/** The only way a product's stock changes: every change is recorded as a movement. */
public interface StockMovementService {

    StockMovementResponse adjust(AdjustStockRequest request, String currentUsername);

    /** The stock a new product starts with: an opening balance by whoever created it, from no supplier. */
    void recordOpeningBalance(Product newProduct, BigDecimal quantity, String currentUsername);

    /**
     * One delivered line into stock; its unit cost becomes the product's cost price. The product must already
     * be locked by the delivery. Returns the receipt, a line of the delivery.
     */
    StockMovement recordReceipt(Product lockedProduct, BigDecimal quantity, BigDecimal unitCost,
                                Delivery delivery, Employee employee);

    /** Takes a cancelled delivery's line back out of stock. The product must already be locked. */
    void recordDeliveryCancellation(Product lockedProduct, BigDecimal quantity, Delivery delivery,
                                    String reason, Employee employee);

    /** Takes a sold line out of stock. The product must already be locked by the sale. */
    void recordSale(Product lockedProduct, BigDecimal quantity, Long saleId, Employee cashier);

    /** Newest first; every filter is optional and {@code from}/{@code to} are inclusive days. */
    PagedResponse<StockMovementResponse> findAll(Long productId, StockMovementType type,
                                                 LocalDate from, LocalDate to, Pageable pageable);
}
