package com.supermarket.stock.service.impl;

import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.product.entity.Product;
import com.supermarket.product.repository.ProductRepository;
import com.supermarket.stock.dto.request.AdjustStockRequest;
import com.supermarket.stock.dto.request.ReceiveStockRequest;
import com.supermarket.stock.dto.response.StockMovementResponse;
import com.supermarket.stock.entity.StockMovement;
import com.supermarket.stock.entity.StockMovementType;
import com.supermarket.stock.entity.StockReferenceType;
import com.supermarket.stock.mapper.StockMovementMapper;
import com.supermarket.stock.repository.StockMovementRepository;
import com.supermarket.stock.service.StockMovementService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockMovementServiceImpl implements StockMovementService {

    private final StockMovementRepository movementRepository;
    private final ProductRepository productRepository;
    private final EmployeeRepository employeeRepository;
    private final StockMovementMapper movementMapper;

    @Override
    @Transactional
    public StockMovementResponse receive(ReceiveStockRequest request, String currentUsername) {
        Employee employee = employee(currentUsername);
        Product product = lockProduct(request.getProductId());

        StockMovement movement = move(product, StockMovementType.RECEIVE, request.getQuantity(), employee);
        movement.setUnitCost(request.getUnitCost());
        movement.setSupplierName(request.getSupplierName());
        movement.setSupplierInvoiceNumber(request.getSupplierInvoiceNumber());
        if (request.getUnitCost() != null) {
            product.setCostPrice(request.getUnitCost());
        }

        StockMovement saved = save(product, movement);
        log.info("Stock received: product id={} sku='{}', quantity={}, stockAfter={}, by={}",
                product.getId(), product.getSku(), request.getQuantity(), saved.getStockAfter(), currentUsername);
        return movementMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public StockMovementResponse adjust(AdjustStockRequest request, String currentUsername) {
        if (!request.getType().isAdjustment()) {
            throw new BusinessValidationException(ErrorMessage.STOCK_MOVEMENT_NOT_MANUAL);
        }
        Employee employee = employee(currentUsername);
        Product product = lockProduct(request.getProductId());

        StockMovement movement = move(product, request.getType(), request.getQuantity(), employee);
        movement.setReason(request.getReason());

        StockMovement saved = save(product, movement);
        log.info("Stock adjusted: product id={} sku='{}', type={}, quantity={}, stockAfter={}, by={}",
                product.getId(), product.getSku(), request.getType(), request.getQuantity(),
                saved.getStockAfter(), currentUsername);
        return movementMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void receiveInitialStock(Product newProduct, BigDecimal quantity, String currentUsername) {
        if (quantity.signum() > 0) {
            save(newProduct, move(newProduct, StockMovementType.RECEIVE, quantity, employee(currentUsername)));
        }
    }

    @Override
    @Transactional
    public void recordSale(Product lockedProduct, BigDecimal quantity, Long saleId, Employee cashier) {
        StockMovement movement = move(lockedProduct, StockMovementType.SALE, quantity, cashier);
        movement.setReferenceType(StockReferenceType.SALE);
        movement.setReferenceId(saleId);
        save(lockedProduct, movement);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StockMovementResponse> findAll(Long productId, StockMovementType type,
                                                        LocalDate from, LocalDate to, Pageable pageable) {
        return PagedResponse.of(movementRepository.findAll(filter(productId, type, from, to), pageable)
                .map(movementMapper::toResponse));
    }

    /**
     * Applies a movement to a locked product: checks the quantity fits the product's unit and that outgoing
     * movements leave stock at zero or above, then sets the new stock. The caller adds details and saves.
     */
    private StockMovement move(Product product, StockMovementType type, BigDecimal quantity, Employee employee) {
        if (!product.getUnitOfMeasure().accepts(quantity)) {
            throw new BusinessValidationException(ErrorMessage.STOCK_QUANTITY_NOT_WHOLE, product.localizedName());
        }
        BigDecimal stock = product.getStockQuantity();
        BigDecimal stockAfter = type.isIncoming() ? stock.add(quantity) : stock.subtract(quantity);
        if (stockAfter.signum() < 0) {
            log.warn("Stock movement blocked: product id={} sku='{}', type={}, available={}, requested={}",
                    product.getId(), product.getSku(), type, stock, quantity);
            throw new BusinessValidationException(ErrorMessage.STOCK_INSUFFICIENT,
                    product.localizedName(), stock, quantity);
        }
        product.setStockQuantity(stockAfter);

        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setType(type);
        movement.setQuantity(quantity);
        movement.setStockAfter(stockAfter);
        movement.setCreatedBy(employee);
        return movement;
    }

    private StockMovement save(Product product, StockMovement movement) {
        productRepository.save(product);
        return movementRepository.save(movement);
    }

    /** Locked so concurrent movements and sales see and change the same stock one at a time. */
    private Product lockProduct(Long productId) {
        return productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.PRODUCT_NOT_FOUND, productId));
    }

    private Employee employee(String username) {
        return employeeRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.EMPLOYEE_USERNAME_NOT_FOUND, username));
    }

    private static Specification<StockMovement> filter(Long productId, StockMovementType type,
                                                       LocalDate from, LocalDate to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (productId != null) {
                predicates.add(cb.equal(root.get("product").get("id"), productId));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from.atStartOfDay()));
            }
            if (to != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), to.plusDays(1).atStartOfDay()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
