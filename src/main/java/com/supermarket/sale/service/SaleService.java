package com.supermarket.sale.service;

import com.supermarket.sale.dto.request.CreateSaleRequest;
import com.supermarket.sale.dto.response.SaleResponse;

import java.util.List;

public interface SaleService {

    SaleResponse create(CreateSaleRequest request, String currentUsername);

    SaleResponse findById(Long id);

    SaleResponse findByReceiptNumber(String receiptNumber);

    List<SaleResponse> findAll();

    List<SaleResponse> findBySession(Long sessionId);

    List<SaleResponse> findByEmployee(Long employeeId);
}
