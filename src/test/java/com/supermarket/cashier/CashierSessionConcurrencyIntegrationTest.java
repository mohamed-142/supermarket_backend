package com.supermarket.cashier;

import com.supermarket.cashier.dto.request.CloseSessionRequest;
import com.supermarket.cashier.dto.request.OpenSessionRequest;
import com.supermarket.cashier.dto.response.CashierSessionResponse;
import com.supermarket.cashier.entity.SessionStatus;
import com.supermarket.cashier.repository.CashierSessionRepository;
import com.supermarket.cashier.service.CashierSessionService;
import com.supermarket.common.BaseIntegrationTest;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.UnauthorizedOperationException;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.entity.Role;
import com.supermarket.employee.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs against a real PostgreSQL instance to prove the single-open-session rule
 * and session ownership hold under concurrency.
 */
class CashierSessionConcurrencyIntegrationTest extends BaseIntegrationTest {

    private static final int CONCURRENT_REQUESTS = 8;

    @Autowired private CashierSessionService sessionService;
    @Autowired private CashierSessionRepository sessionRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void concurrentOpenRequests_forSameEmployee_openExactlyOneSession() throws Exception {
        Employee cashier = createEmployee(Role.CASHIER);

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT_REQUESTS);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < CONCURRENT_REQUESTS; i++) {
            Callable<Boolean> open = () -> {
                start.await();
                try {
                    sessionService.openSession(cashier.getUsername(), openRequest());
                    return true;
                } catch (BusinessValidationException alreadyOpen) {
                    return false;
                }
            };
            results.add(pool.submit(open));
        }
        start.countDown();

        int opened = 0;
        for (Future<Boolean> result : results) {
            if (result.get(30, TimeUnit.SECONDS)) {
                opened++;
            }
        }
        pool.shutdown();

        assertThat(opened).isEqualTo(1);
        Integer openSessions = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cashier_sessions WHERE employee_id = ? AND status = 'OPEN'",
                Integer.class, cashier.getId());
        assertThat(openSessions).isEqualTo(1);
    }

    @Test
    void database_rejectsSecondOpenSessionForSameEmployee() {
        Employee cashier = createEmployee(Role.CASHIER);
        sessionService.openSession(cashier.getUsername(), openRequest());

        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO cashier_sessions (employee_id, opened_at, opening_cash, status) VALUES (?, NOW(), 0, 'OPEN')",
                cashier.getId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_cashier_sessions_employee_open");
    }

    @Test
    void closedSessionsDoNotBlockOpeningANewOne() {
        Employee cashier = createEmployee(Role.CASHIER);
        CashierSessionResponse first = sessionService.openSession(cashier.getUsername(), openRequest());
        sessionService.closeSession(first.getId(), cashier.getUsername(), closeRequest());

        CashierSessionResponse second = sessionService.openSession(cashier.getUsername(), openRequest());

        assertThat(second.getId()).isNotEqualTo(first.getId());
        assertThat(second.getStatus()).isEqualTo(SessionStatus.OPEN);
    }

    @Test
    void cashierCannotCloseAnotherCashiersSession() {
        Employee owner = createEmployee(Role.CASHIER);
        Employee intruder = createEmployee(Role.CASHIER);
        CashierSessionResponse session = sessionService.openSession(owner.getUsername(), openRequest());

        assertThatThrownBy(() -> sessionService.closeSession(session.getId(), intruder.getUsername(), closeRequest()))
                .isInstanceOf(UnauthorizedOperationException.class);

        assertThat(sessionRepository.findById(session.getId()).orElseThrow().getStatus())
                .isEqualTo(SessionStatus.OPEN);
    }

    @Test
    void adminCanCloseAnyCashiersSession() {
        Employee owner = createEmployee(Role.CASHIER);
        Employee admin = createEmployee(Role.ADMIN);
        CashierSessionResponse session = sessionService.openSession(owner.getUsername(), openRequest());

        CashierSessionResponse closed = sessionService.closeSession(session.getId(), admin.getUsername(), closeRequest());

        assertThat(closed.getStatus()).isEqualTo(SessionStatus.CLOSED);
        assertThat(closed.getExpectedClosingCash()).isEqualByComparingTo("100.00");
    }

    private Employee createEmployee(Role role) {
        Employee employee = new Employee();
        employee.setUsername(role.name().toLowerCase() + "-" + UUID.randomUUID().toString().substring(0, 8));
        employee.setFullName("Session Test " + role);
        employee.setPasswordHash("not-used");
        employee.setRole(role);
        return employeeRepository.save(employee);
    }

    private static OpenSessionRequest openRequest() {
        OpenSessionRequest request = new OpenSessionRequest();
        request.setOpeningCash(new BigDecimal("100.00"));
        return request;
    }

    private static CloseSessionRequest closeRequest() {
        CloseSessionRequest request = new CloseSessionRequest();
        request.setClosingCash(new BigDecimal("100.00"));
        return request;
    }
}
