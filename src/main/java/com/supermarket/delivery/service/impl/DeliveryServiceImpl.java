package com.supermarket.delivery.service.impl;

import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.storage.ImageStorage;
import com.supermarket.common.storage.ImageStorage.CheckedImage;
import com.supermarket.common.storage.StoredFile;
import com.supermarket.delivery.dto.request.CancelDeliveryRequest;
import com.supermarket.delivery.dto.request.CreateDeliveryRequest;
import com.supermarket.delivery.dto.request.MoveDeliveryRequest;
import com.supermarket.delivery.dto.response.DeliveryResponse;
import com.supermarket.delivery.dto.response.DeliverySummaryResponse;
import com.supermarket.delivery.entity.Delivery;
import com.supermarket.delivery.entity.DeliveryPhoto;
import com.supermarket.delivery.entity.DeliveryStatus;
import com.supermarket.delivery.mapper.DeliveryMapper;
import com.supermarket.delivery.repository.DeliveryRepository;
import com.supermarket.delivery.service.DeliveryService;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.product.entity.Product;
import com.supermarket.product.repository.ProductRepository;
import com.supermarket.stock.entity.StockMovement;
import com.supermarket.stock.entity.StockMovementType;
import com.supermarket.stock.service.StockMovementService;
import com.supermarket.supplier.dto.response.SupplierResponse;
import com.supermarket.supplier.entity.Supplier;
import com.supermarket.supplier.mapper.SupplierMapper;
import com.supermarket.supplier.repository.SupplierRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryServiceImpl implements DeliveryService {

    public static final int MAX_PHOTOS = 3;
    private static final String PHOTO_FOLDER = "deliveries/";
    private static final String NUMBER_PREFIX = "DLV-";
    private static final DateTimeFormatter NUMBER_DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final String NUMBER_FORMAT = "%s%04d";
    /** Arbitrary constant naming the delivery-number lock among the app's advisory locks. */
    private static final long NUMBERING_LOCK = 0x44_4C_56L;
    private static final int MAX_QUANTITY_SCALE = 3;
    private static final int MAX_QUANTITY_INTEGER_DIGITS = 9;
    private static final int MAX_COST_SCALE = 2;
    private static final int MAX_COST_INTEGER_DIGITS = 8;

    private final DeliveryRepository deliveryRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final EmployeeRepository employeeRepository;
    private final StockMovementService stockMovementService;
    private final ImageStorage imageStorage;
    private final DeliveryMapper deliveryMapper;
    private final SupplierMapper supplierMapper;

    @Override
    @Transactional
    public DeliveryResponse receive(CreateDeliveryRequest request, List<MultipartFile> photos, String currentUsername) {
        Employee employee = employee(currentUsername);
        Supplier supplier = activeSupplier(request.getSupplierId());
        if (supplier.getIsPlaceholder() && request.getSupplierNote() == null) {
            throw new BusinessValidationException(ErrorMessage.DELIVERY_EXTERNAL_NOTE_REQUIRED);
        }
        List<CheckedImage> images = checkPhotos(photos);
        Map<Long, Product> products = lockAndCheckLines(request.getLines());

        Delivery delivery = new Delivery();
        delivery.setDeliveryNumber(nextNumber());
        delivery.setSupplier(supplier);
        delivery.setSupplierNote(request.getSupplierNote());
        delivery.setInvoiceNumber(request.getInvoiceNumber());
        delivery.setCreatedBy(employee);
        delivery.setTotalCost(request.getLines().stream()
                .map(line -> Delivery.lineTotal(line.getQuantity(), line.getUnitCost()))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        deliveryRepository.save(delivery);

        for (CreateDeliveryRequest.Line line : request.getLines()) {
            delivery.getMovements().add(stockMovementService.recordReceipt(products.get(line.getProductId()),
                    line.getQuantity(), line.getUnitCost(), delivery, employee));
        }
        for (CheckedImage image : images) {
            delivery.getPhotos().add(photo(delivery, image));
        }
        Delivery saved = deliveryRepository.save(delivery);
        log.info("Delivery received: number={}, supplier id={}, lines={}, total={}, photos={}, by={}",
                saved.getDeliveryNumber(), supplier.getId(), request.getLines().size(), saved.getTotalCost(),
                images.size(), currentUsername);
        return deliveryMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryResponse findById(Long id) {
        return deliveryMapper.toResponse(delivery(id));
    }

    @Override
    @Transactional
    public DeliveryResponse moveToSupplier(Long id, MoveDeliveryRequest request) {
        Delivery delivery = delivery(id);
        if (!delivery.getSupplier().getIsPlaceholder()) {
            throw new BusinessValidationException(ErrorMessage.DELIVERY_SUPPLIER_FIXED,
                    delivery.getDeliveryNumber(), delivery.getSupplier().localizedName());
        }
        Supplier supplier = activeSupplier(request.getSupplierId());
        if (supplier.getIsPlaceholder()) {
            throw new BusinessValidationException(ErrorMessage.DELIVERY_ALREADY_EXTERNAL, delivery.getDeliveryNumber());
        }
        delivery.setSupplier(supplier);
        log.info("Delivery {} moved to supplier id={}", delivery.getDeliveryNumber(), supplier.getId());
        return deliveryMapper.toResponse(deliveryRepository.save(delivery));
    }

    @Override
    @Transactional
    public DeliveryResponse cancel(Long id, CancelDeliveryRequest request, String currentUsername) {
        Employee employee = employee(currentUsername);
        Delivery delivery = deliveryRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.DELIVERY_NOT_FOUND, id));
        if (delivery.getStatus() == DeliveryStatus.CANCELLED) {
            throw new BusinessValidationException(ErrorMessage.DELIVERY_ALREADY_CANCELLED, delivery.getDeliveryNumber());
        }
        List<StockMovement> receipts = delivery.getMovements().stream()
                .filter(movement -> movement.getType() == StockMovementType.RECEIVE)
                .toList();
        Map<Long, Product> products = productRepository.findAllByIdForUpdate(
                        receipts.stream().map(receipt -> receipt.getProduct().getId()).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Product::getId, Function.identity()));

        // every line is checked before any stock changes, so a cancellation happens whole or not at all
        for (StockMovement receipt : receipts) {
            Product product = products.get(receipt.getProduct().getId());
            if (product.getStockQuantity().compareTo(receipt.getQuantity()) < 0) {
                log.warn("Delivery {} not cancelled: product id={} has {} in stock, the delivery added {}",
                        delivery.getDeliveryNumber(), product.getId(), product.getStockQuantity(), receipt.getQuantity());
                throw new BusinessValidationException(ErrorMessage.DELIVERY_CANCEL_INSUFFICIENT_STOCK,
                        delivery.getDeliveryNumber(), product.localizedName(),
                        product.getStockQuantity(), receipt.getQuantity());
            }
        }
        for (StockMovement receipt : receipts) {
            stockMovementService.recordDeliveryCancellation(products.get(receipt.getProduct().getId()),
                    receipt.getQuantity(), delivery, request.getReason(), employee);
        }
        delivery.setStatus(DeliveryStatus.CANCELLED);
        delivery.setCancelReason(request.getReason());
        delivery.setCancelledAt(LocalDateTime.now());
        delivery.setCancelledBy(employee);
        Delivery saved = deliveryRepository.save(delivery);
        log.info("Delivery cancelled: number={}, lines={}, by={}", saved.getDeliveryNumber(), receipts.size(),
                currentUsername);
        return deliveryMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<DeliverySummaryResponse> findAll(Long supplierId, DeliveryStatus status,
                                                          LocalDate from, LocalDate to, Pageable pageable) {
        return PagedResponse.of(deliveryRepository.findAll(filter(supplierId, status, from, to), pageable)
                .map(deliveryMapper::toSummary));
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierResponse lastSupplier(Long productId) {
        return deliveryRepository.findSuppliersOfProduct(productId, PageRequest.of(0, 1)).stream()
                .findFirst()
                .map(supplierMapper::toResponse)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public StoredFile photo(Long deliveryId, Long photoId) {
        Delivery delivery = delivery(deliveryId);
        DeliveryPhoto photo = delivery.getPhotos().stream()
                .filter(candidate -> candidate.getId().equals(photoId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorMessage.DELIVERY_PHOTO_NOT_FOUND, photoId, delivery.getDeliveryNumber()));
        return imageStorage.get(photo.getStorageKey());
    }

    private Supplier activeSupplier(Long supplierId) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.SUPPLIER_NOT_FOUND, supplierId));
        if (!supplier.getIsActive()) {
            throw new BusinessValidationException(ErrorMessage.SUPPLIER_INACTIVE, supplier.localizedName());
        }
        return supplier;
    }

    private List<CheckedImage> checkPhotos(List<MultipartFile> photos) {
        if (photos == null) {
            return List.of();
        }
        if (photos.size() > MAX_PHOTOS) {
            throw new BusinessValidationException(ErrorMessage.DELIVERY_TOO_MANY_PHOTOS,
                    photos.size(), MAX_PHOTOS, photos.size() - MAX_PHOTOS);
        }
        return photos.stream().map(imageStorage::check).toList();
    }

    /**
     * Locks the delivered products (in id order, like sales, so the two never deadlock) and checks every line,
     * so a wrong line stops the delivery before any stock changes. Messages count lines from 1, as on screen.
     */
    private Map<Long, Product> lockAndCheckLines(List<CreateDeliveryRequest.Line> lines) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).getProductId() == null) {
                throw new BusinessValidationException(ErrorMessage.DELIVERY_LINE_NO_PRODUCT, i + 1);
            }
        }
        Map<Long, Product> products = productRepository.findAllByIdForUpdate(
                        lines.stream().map(CreateDeliveryRequest.Line::getProductId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Product::getId, Function.identity()));

        Map<Long, Integer> lineOfProduct = new HashMap<>();
        for (int i = 0; i < lines.size(); i++) {
            int lineNumber = i + 1;
            CreateDeliveryRequest.Line line = lines.get(i);
            Product product = products.get(line.getProductId());
            if (product == null) {
                throw new BusinessValidationException(ErrorMessage.DELIVERY_LINE_PRODUCT_NOT_FOUND,
                        lineNumber, line.getProductId());
            }
            Integer earlierLine = lineOfProduct.putIfAbsent(product.getId(), lineNumber);
            if (earlierLine != null) {
                throw new BusinessValidationException(ErrorMessage.DELIVERY_LINE_DUPLICATE,
                        lineNumber, product.localizedName(), earlierLine);
            }
            if (!product.getIsActive()) {
                throw new BusinessValidationException(ErrorMessage.DELIVERY_LINE_PRODUCT_INACTIVE,
                        lineNumber, product.localizedName());
            }
            checkQuantity(lineNumber, product, line.getQuantity());
            checkUnitCost(lineNumber, product, line.getUnitCost());
        }
        return products;
    }

    private static void checkQuantity(int lineNumber, Product product, BigDecimal quantity) {
        if (quantity == null) {
            throw new BusinessValidationException(ErrorMessage.DELIVERY_LINE_QUANTITY_MISSING,
                    lineNumber, product.localizedName());
        }
        if (!fits(quantity, MAX_QUANTITY_INTEGER_DIGITS, MAX_QUANTITY_SCALE)) {
            throw new BusinessValidationException(ErrorMessage.DELIVERY_LINE_QUANTITY_INVALID,
                    lineNumber, product.localizedName());
        }
        if (!product.getUnitOfMeasure().accepts(quantity)) {
            throw new BusinessValidationException(ErrorMessage.DELIVERY_LINE_QUANTITY_NOT_WHOLE,
                    lineNumber, product.localizedName());
        }
    }

    private static void checkUnitCost(int lineNumber, Product product, BigDecimal unitCost) {
        if (unitCost == null) {
            throw new BusinessValidationException(ErrorMessage.DELIVERY_LINE_UNIT_COST_MISSING,
                    lineNumber, product.localizedName());
        }
        if (!fits(unitCost, MAX_COST_INTEGER_DIGITS, MAX_COST_SCALE)) {
            throw new BusinessValidationException(ErrorMessage.DELIVERY_LINE_UNIT_COST_INVALID,
                    lineNumber, product.localizedName());
        }
    }

    /** Above zero, and small and precise enough for its column. */
    private static boolean fits(BigDecimal value, int integerDigits, int scale) {
        BigDecimal plain = value.stripTrailingZeros();
        return value.signum() > 0
                && Math.max(plain.scale(), 0) <= scale
                && plain.precision() - plain.scale() <= integerDigits;
    }

    /** DLV-YYYYMMDD-NNNN: the day's next number, taken under a lock held until this delivery is saved. */
    private String nextNumber() {
        deliveryRepository.lockNumbering(NUMBERING_LOCK);
        String prefix = NUMBER_PREFIX + LocalDate.now().format(NUMBER_DATE) + "-";
        String last = deliveryRepository.findLastNumber(prefix);
        int next = last == null ? 1 : Integer.parseInt(last.substring(prefix.length())) + 1;
        return String.format(NUMBER_FORMAT, prefix, next);
    }

    private DeliveryPhoto photo(Delivery delivery, CheckedImage image) {
        DeliveryPhoto photo = new DeliveryPhoto();
        photo.setDelivery(delivery);
        photo.setStorageKey(imageStorage.store(PHOTO_FOLDER + delivery.getId(), image));
        photo.setContentType(image.type().contentType());
        photo.setSizeBytes((long) image.content().length);
        return photo;
    }

    private Delivery delivery(Long id) {
        return deliveryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.DELIVERY_NOT_FOUND, id));
    }

    private Employee employee(String username) {
        return employeeRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.EMPLOYEE_USERNAME_NOT_FOUND, username));
    }

    private static Specification<Delivery> filter(Long supplierId, DeliveryStatus status, LocalDate from, LocalDate to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (supplierId != null) {
                predicates.add(cb.equal(root.get("supplier").get("id"), supplierId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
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
