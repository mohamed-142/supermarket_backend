package com.supermarket.sale.service;

import com.supermarket.common.response.PagedResponse;
import com.supermarket.sale.dto.request.CreateSaleRequest;
import com.supermarket.sale.dto.response.SaleResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface SaleService {

    SaleResponse create(CreateSaleRequest request, String currentUsername);

    SaleResponse findById(Long id);

    SaleResponse findByReceiptNumber(String receiptNumber);

    PagedResponse<SaleResponse> findAll(Pageable pageable);

    List<SaleResponse> findBySession(Long sessionId);

    PagedResponse<SaleResponse> findByEmployee(Long employeeId, Pageable pageable);
}
