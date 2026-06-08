package com.supermarket.cashier.service;

import com.supermarket.cashier.dto.request.CloseSessionRequest;
import com.supermarket.cashier.dto.request.OpenSessionRequest;
import com.supermarket.cashier.dto.response.CashierSessionResponse;

import java.util.List;

public interface CashierSessionService {

    CashierSessionResponse openSession(String username, OpenSessionRequest request);

    CashierSessionResponse closeSession(Long sessionId, CloseSessionRequest request);

    CashierSessionResponse findById(Long id);

    CashierSessionResponse findActiveSession(String username);

    List<CashierSessionResponse> findAll();

    List<CashierSessionResponse> findByEmployee(Long employeeId);
}
