package com.supermarket.sale.service.impl;

import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.entity.SessionStatus;
import com.supermarket.cashier.repository.CashierSessionRepository;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.product.entity.Product;
import com.supermarket.product.repository.ProductRepository;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.sale.dto.request.CreateSaleRequest;
import com.supermarket.sale.dto.request.SaleItemRequest;
import com.supermarket.sale.dto.response.SaleResponse;
import com.supermarket.sale.entity.Sale;
import com.supermarket.sale.entity.SaleItem;
import com.supermarket.sale.mapper.SaleMapper;
import com.supermarket.sale.repository.SaleRepository;
import com.supermarket.sale.service.SaleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SaleServiceImpl implements SaleService {

    private static final int MONEY_SCALE = 2;

    private final SaleRepository saleRepository;
    private final EmployeeRepository employeeRepository;
    private final CashierSessionRepository sessionRepository;
    private final ProductRepository productRepository;
    private final SaleMapper saleMapper;

    @Override
    @Transactional
    public SaleResponse create(CreateSaleRequest request, String currentUsername) {
        // Rule #9: cashier must have an open session
        Employee employee = employeeRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + currentUsername));

        // Locked so the session cannot be closed while this sale is being recorded
        CashierSession session = sessionRepository
                .findByEmployeeIdAndStatusForUpdate(employee.getId(), SessionStatus.OPEN)
                .orElseThrow(() -> {
                    log.warn("Sale rejected: no open session for employee='{}'", currentUsername);
                    return new BusinessValidationException(
                            "No open session found. Open a cashier session before creating a sale.");
                });

        // Rules #7 & #8: validate products and stock
        List<ResolvedItem> resolvedItems = resolveAndValidate(request.getItems());

        // Rule #6: totals calculated on backend only
        BigDecimal subtotal = resolvedItems.stream()
                .map(ResolvedItem::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discount = request.getDiscount() != null ? request.getDiscount() : BigDecimal.ZERO;
        if (discount.compareTo(subtotal) > 0) {
            log.warn("Sale rejected: discount={} exceeds subtotal={} for employee='{}'", discount, subtotal, currentUsername);
            throw new BusinessValidationException(
                    "Discount (" + discount + ") cannot exceed the subtotal (" + subtotal + ")");
        }
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal total = subtotal.subtract(discount).add(tax);

        // Rule #4: receipt numbers must be unique
        Sale sale = new Sale();
        sale.setReceiptNumber(generateReceiptNumber());
        sale.setEmployee(employee);
        sale.setSession(session);
        sale.setSubtotal(subtotal);
        sale.setDiscount(discount);
        sale.setTax(tax);
        sale.setTotal(total);
        sale.setPaymentMethod(request.getPaymentMethod());

        // Rule #2: SaleItem stores product price snapshot
        List<SaleItem> items = new ArrayList<>();
        for (ResolvedItem ri : resolvedItems) {
            SaleItem item = new SaleItem();
            item.setSale(sale);
            item.setProduct(ri.product());
            item.setQuantity(ri.quantity());
            item.setUnitPrice(ri.unitPrice());
            item.setTotalPrice(ri.lineTotal());
            item.setManualWeight(ri.manualWeight());
            items.add(item);
        }
        sale.setItems(items);

        // Rule #1: stock decreases only after successful sale completion
        Sale savedSale = saleRepository.save(sale);
        resolvedItems.forEach(ri -> {
            BigDecimal newStock = ri.product().getStockQuantity().subtract(ri.quantity());
            ri.product().setStockQuantity(newStock);
            productRepository.save(ri.product());
            if (newStock.compareTo(ri.product().getMinimumStockLevel()) <= 0) {
                log.warn("Low stock after sale: product id={} sku='{}', stock={}, minimum={}",
                        ri.product().getId(), ri.product().getSku(), newStock, ri.product().getMinimumStockLevel());
            }
        });

        log.info("Sale created: receipt={}, items={}, subtotal={}, discount={}, total={}, payment={}, employee={}, session={}",
                savedSale.getReceiptNumber(), resolvedItems.size(), subtotal, discount, total,
                request.getPaymentMethod(), currentUsername, session.getId());
        return saleMapper.toResponse(savedSale);
    }

    @Override
    @Transactional(readOnly = true)
    public SaleResponse findById(Long id) {
        return saleRepository.findById(id)
                .map(saleMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public SaleResponse findByReceiptNumber(String receiptNumber) {
        return saleRepository.findByReceiptNumber(receiptNumber)
                .map(saleMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Sale not found with receipt number: " + receiptNumber));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SaleResponse> findAll(Pageable pageable) {
        return PagedResponse.of(saleRepository.findAll(pageable).map(saleMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SaleResponse> findBySession(Long sessionId) {
        return saleRepository.findBySessionId(sessionId).stream().map(saleMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SaleResponse> findByEmployee(Long employeeId, Pageable pageable) {
        return PagedResponse.of(saleRepository.findByEmployeeId(employeeId, pageable).map(saleMapper::toResponse));
    }

    /**
     * Merges duplicate product lines, locks the product rows and validates availability.
     * Locking guarantees that the stock check and the stock decrement see the same value,
     * so concurrent sales cannot oversell a product.
     */
    private List<ResolvedItem> resolveAndValidate(List<SaleItemRequest> items) {
        Map<Long, BigDecimal> quantitiesByProduct = new LinkedHashMap<>();
        Set<Long> manualWeightProducts = new HashSet<>();
        items.forEach(req -> {
            quantitiesByProduct.merge(req.getProductId(), req.getQuantity(), BigDecimal::add);
            if (req.isManualWeight()) {
                manualWeightProducts.add(req.getProductId());
            }
        });

        Map<Long, Product> lockedProducts = productRepository.findAllByIdForUpdate(quantitiesByProduct.keySet())
                .stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        return quantitiesByProduct.entrySet().stream().map(entry -> {
            Long productId = entry.getKey();
            BigDecimal quantity = entry.getValue();
            Product product = lockedProducts.get(productId);
            if (product == null) {
                throw new ResourceNotFoundException("Product not found with id: " + productId);
            }

            if (!Boolean.TRUE.equals(product.getIsActive())) {
                log.warn("Sale blocked: product id={} sku='{}' is inactive", product.getId(), product.getSku());
                throw new BusinessValidationException(
                        "Product '" + product.getName() + "' is not available for sale");
            }
            if (!product.getUnitOfMeasure().accepts(quantity)) {
                log.warn("Sale blocked: fractional quantity={} for product id={} sold by {}",
                        quantity, product.getId(), product.getUnitOfMeasure());
                throw new BusinessValidationException(
                        "Quantity for '" + product.getName() + "' must be a whole number");
            }

            if (product.getStockQuantity().compareTo(quantity) < 0) {
                log.warn("Sale blocked: insufficient stock for product id={} sku='{}', available={}, requested={}",
                        product.getId(), product.getSku(), product.getStockQuantity(), quantity);
                throw new BusinessValidationException(
                        "Insufficient stock for '" + product.getName() +
                        "'. Available: " + product.getStockQuantity() +
                        ", requested: " + quantity);
            }

            return new ResolvedItem(product, quantity, product.getSellingPrice(),
                    manualWeightProducts.contains(productId));
        }).toList();
    }

    private String generateReceiptNumber() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "REC-" + date + "-" + suffix;
    }

    private record ResolvedItem(Product product, BigDecimal quantity, BigDecimal unitPrice, boolean manualWeight) {

        /** Each line is rounded on its own; the subtotal is the sum of rounded lines, as printed on the receipt. */
        BigDecimal lineTotal() {
            return unitPrice.multiply(quantity).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        }
    }
}
