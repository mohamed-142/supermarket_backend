package com.supermarket.cashier.service;

import com.supermarket.cashier.dto.request.CloseSessionRequest;
import com.supermarket.cashier.dto.request.OpenSessionRequest;
import com.supermarket.cashier.dto.response.CashierSessionResponse;
import com.supermarket.common.response.PagedResponse;
import org.springframework.data.domain.Pageable;

public interface CashierSessionService {

    CashierSessionResponse openSession(String username, OpenSessionRequest request);

    CashierSessionResponse closeSession(Long sessionId, String username, CloseSessionRequest request);

    CashierSessionResponse findById(Long id);

    CashierSessionResponse findActiveSession(String username);

    PagedResponse<CashierSessionResponse> findAll(Pageable pageable);

    PagedResponse<CashierSessionResponse> findByEmployee(Long employeeId, Pageable pageable);
}
