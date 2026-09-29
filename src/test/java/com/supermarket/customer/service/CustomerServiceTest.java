package com.supermarket.customer.service;

import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.customer.dto.request.CreateCustomerRequest;
import com.supermarket.customer.dto.request.UpdateCustomerRequest;
import com.supermarket.customer.dto.response.CustomerResponse;
import com.supermarket.customer.entity.Customer;
import com.supermarket.customer.mapper.CustomerMapper;
import com.supermarket.customer.repository.CustomerRepository;
import com.supermarket.customer.service.impl.CustomerServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerMapper customerMapper;
    @InjectMocks private CustomerServiceImpl customerService;

    private Customer customer;
    private CustomerResponse customerResponse;

    @BeforeEach
    void setUp() {
        customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 1L);
        customer.setFullName("Sara Ali");
        customer.setPhone("01000000000");

        customerResponse = new CustomerResponse();
        customerResponse.setId(1L);
        customerResponse.setFullName("Sara Ali");
        customerResponse.setPhone("01000000000");
    }

    // --- create ---

    @Test
    void create_success_assignsGeneratedCustomerCode() {
        CreateCustomerRequest request = createRequest("01000000000");
        when(customerRepository.existsByPhone("01000000000")).thenReturn(false);
        when(customerMapper.toEntity(request)).thenReturn(customer);
        when(customerRepository.existsByCustomerCode(anyString())).thenReturn(false);
        when(customerRepository.save(customer)).thenReturn(customer);
        when(customerMapper.toResponse(customer)).thenReturn(customerResponse);

        CustomerResponse result = customerService.create(request);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(customer.getCustomerCode()).matches("CUST-[0-9A-F]{8}");
    }

    @Test
    void create_generatedCodeCollision_retriesUntilUnique() {
        CreateCustomerRequest request = createRequest("01000000000");
        when(customerRepository.existsByPhone("01000000000")).thenReturn(false);
        when(customerMapper.toEntity(request)).thenReturn(customer);
        when(customerRepository.existsByCustomerCode(anyString())).thenReturn(true, false);
        when(customerRepository.save(customer)).thenReturn(customer);
        when(customerMapper.toResponse(customer)).thenReturn(customerResponse);

        customerService.create(request);

        verify(customerRepository, times(2)).existsByCustomerCode(anyString());
    }

    @Test
    void create_duplicatePhone_throwsDuplicateResourceException() {
        when(customerRepository.existsByPhone("01000000000")).thenReturn(true);

        assertThatThrownBy(() -> customerService.create(createRequest("01000000000")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("01000000000");
        verify(customerRepository, never()).save(any());
    }

    // --- findById ---

    @Test
    void findById_success() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerMapper.toResponse(customer)).thenReturn(customerResponse);

        assertThat(customerService.findById(1L).getFullName()).isEqualTo("Sara Ali");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // --- findAll ---

    @Test
    @SuppressWarnings("unchecked")
    void findAll_returnsPagedResponse() {
        var pageable = PageRequest.of(0, 25);
        when(customerRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(customer), pageable, 1));
        when(customerMapper.toResponse(customer)).thenReturn(customerResponse);

        PagedResponse<CustomerResponse> result = customerService.findAll("sara", true, pageable);

        assertThat(result.getItems()).containsExactly(customerResponse);
        assertThat(result.getMeta().getTotalElements()).isEqualTo(1);
    }

    // --- update ---

    @Test
    void update_success() {
        UpdateCustomerRequest request = updateRequest("01111111111");
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerRepository.existsByPhoneAndIdNot("01111111111", 1L)).thenReturn(false);
        when(customerRepository.save(customer)).thenReturn(customer);
        when(customerMapper.toResponse(customer)).thenReturn(customerResponse);

        customerService.update(1L, request);

        verify(customerMapper).updateEntity(request, customer);
        verify(customerRepository).save(customer);
    }

    @Test
    void update_phoneTakenByAnotherCustomer_throwsDuplicateResourceException() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerRepository.existsByPhoneAndIdNot("01111111111", 1L)).thenReturn(true);

        assertThatThrownBy(() -> customerService.update(1L, updateRequest("01111111111")))
                .isInstanceOf(DuplicateResourceException.class);
        verify(customerRepository, never()).save(any());
    }

    @Test
    void update_notFound_throwsResourceNotFoundException() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.update(99L, updateRequest("01111111111")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // --- delete ---

    @Test
    void delete_success() {
        when(customerRepository.existsById(1L)).thenReturn(true);

        customerService.delete(1L);

        verify(customerRepository).deleteById(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(customerRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> customerService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(customerRepository, never()).deleteById(any());
    }

    @Test
    void create_passesMappedEntityToRepository() {
        CreateCustomerRequest request = createRequest("01000000000");
        when(customerRepository.existsByPhone("01000000000")).thenReturn(false);
        when(customerMapper.toEntity(request)).thenReturn(customer);
        when(customerRepository.existsByCustomerCode(anyString())).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenReturn(customer);
        when(customerMapper.toResponse(customer)).thenReturn(customerResponse);

        customerService.create(request);

        ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(saved.capture());
        assertThat(saved.getValue().getCustomerCode()).isNotBlank();
    }

    private static CreateCustomerRequest createRequest(String phone) {
        CreateCustomerRequest request = new CreateCustomerRequest();
        request.setFullName("Sara Ali");
        request.setPhone(phone);
        return request;
    }

    private static UpdateCustomerRequest updateRequest(String phone) {
        UpdateCustomerRequest request = new UpdateCustomerRequest();
        request.setFullName("Sara Ali");
        request.setPhone(phone);
        return request;
    }
}
