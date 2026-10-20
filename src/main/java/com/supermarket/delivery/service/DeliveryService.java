package com.supermarket.delivery.service;

import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.storage.StoredFile;
import com.supermarket.delivery.dto.request.CancelDeliveryRequest;
import com.supermarket.delivery.dto.request.CreateDeliveryRequest;
import com.supermarket.delivery.dto.request.MoveDeliveryRequest;
import com.supermarket.delivery.dto.response.DeliveryResponse;
import com.supermarket.delivery.dto.response.DeliverySummaryResponse;
import com.supermarket.delivery.entity.DeliveryStatus;
import com.supermarket.supplier.dto.response.SupplierResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

/** Goods received from suppliers: the only way stock is received. */
public interface DeliveryService {

    /**
     * Saves the whole delivery at once: every line goes into stock as a receipt linked to it, with the
     * invoice photos. If any line or photo is wrong, nothing is saved.
     */
    DeliveryResponse receive(CreateDeliveryRequest request, List<MultipartFile> photos, String currentUsername);

    DeliveryResponse findById(Long id);

    /** Moves a delivery recorded under "New external supplier" to the real supplier; others never change supplier. */
    DeliveryResponse moveToSupplier(Long id, MoveDeliveryRequest request);

    /**
     * Takes every line back out of stock and marks the delivery cancelled, with the reason. Only if all of its
     * goods are still in stock; otherwise nothing changes. The delivery stays on record.
     */
    DeliveryResponse cancel(Long id, CancelDeliveryRequest request, String currentUsername);

    /** Newest first; every filter is optional and {@code from}/{@code to} are inclusive days. */
    PagedResponse<DeliverySummaryResponse> findAll(Long supplierId, DeliveryStatus status,
                                                   LocalDate from, LocalDate to, Pageable pageable);

    /** The real, active supplier the product last came from, or null if there is none. */
    SupplierResponse lastSupplier(Long productId);

    StoredFile photo(Long deliveryId, Long photoId);
}
