package com.supermarket.delivery.controller;

import com.supermarket.common.response.ApiResponse;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.storage.StoredFile;
import com.supermarket.delivery.dto.request.CancelDeliveryRequest;
import com.supermarket.delivery.dto.request.CreateDeliveryRequest;
import com.supermarket.delivery.dto.request.MoveDeliveryRequest;
import com.supermarket.delivery.dto.response.DeliveryResponse;
import com.supermarket.delivery.dto.response.DeliverySummaryResponse;
import com.supermarket.delivery.entity.DeliveryStatus;
import com.supermarket.delivery.service.DeliveryService;
import com.supermarket.supplier.dto.response.SupplierResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Deliveries", description = "Goods received from suppliers")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/deliveries")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class DeliveryController {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final DeliveryService deliveryService;

    @Operation(summary = "Receive a delivery: supplier, invoice, product lines and up to 3 invoice photos, saved at once")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DeliveryResponse>> receive(
            @Valid @RequestPart("delivery") CreateDeliveryRequest request,
            @RequestPart(value = "photos", required = false) List<MultipartFile> photos,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Delivery received",
                deliveryService.receive(request, photos, authentication.getName())));
    }

    @Operation(summary = "Deliveries, newest first (paginated)")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<DeliverySummaryResponse>>> findAll(
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) DeliveryStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        PageRequest pageable = PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE), NEWEST_FIRST);
        return ResponseEntity.ok(ApiResponse.success(deliveryService.findAll(supplierId, status, from, to, pageable)));
    }

    @Operation(summary = "A delivery with its lines")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DeliveryResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(deliveryService.findById(id)));
    }

    @Operation(summary = "Move a delivery from New external supplier to the real supplier")
    @PutMapping("/{id}/supplier")
    public ResponseEntity<ApiResponse<DeliveryResponse>> moveToSupplier(
            @PathVariable Long id, @Valid @RequestBody MoveDeliveryRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Delivery moved", deliveryService.moveToSupplier(id, request)));
    }

    @Operation(summary = "Cancel a delivery: its goods go back out of stock; it stays on record with the reason")
    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<DeliveryResponse>> cancel(
            @PathVariable Long id, @Valid @RequestBody CancelDeliveryRequest request, Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success("Delivery cancelled",
                deliveryService.cancel(id, request, authentication.getName())));
    }

    @Operation(summary = "The real supplier a product last came from (null if none), to pre-fill the delivery")
    @GetMapping("/last-supplier")
    public ResponseEntity<ApiResponse<SupplierResponse>> lastSupplier(@RequestParam Long productId) {
        return ResponseEntity.ok(ApiResponse.success(deliveryService.lastSupplier(productId)));
    }

    @Operation(summary = "A photo of the delivery's invoice")
    @GetMapping("/{id}/photos/{photoId}")
    public ResponseEntity<byte[]> photo(@PathVariable Long id, @PathVariable Long photoId) {
        StoredFile photo = deliveryService.photo(id, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(CacheControl.noStore())
                .body(photo.content());
    }
}
